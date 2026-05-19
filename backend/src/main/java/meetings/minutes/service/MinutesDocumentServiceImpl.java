package meetings.minutes.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.User;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesDocument;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.repository.MinutesDocumentRepository;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.document.MinutesDocumentContextAssembler;
import meetings.minutes.service.document.layout.DocumentSectionPlanAssembler;
import meetings.minutes.service.document.layout.PdfPaginationEngine;
import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.DocumentSectionPlan;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.MinutesDocxRenderer;
import meetings.minutes.service.document.renderer.MinutesHwpRenderer;
import meetings.minutes.service.document.renderer.MinutesPdfRenderer;
import meetings.minutes.service.document.renderer.model.PdfRenderOptions;
import meetings.minutes.service.document.renderer.model.RenderedDocument;
import meetings.minutes.service.model.MinutesDocumentGenerateRequestDto;
import meetings.minutes.service.model.MinutesDocumentResultDto;
import meetings.minutes.validator.MinutesDocumentAccessValidator;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.session.validator.SessionValidator;
import meetings.stt.service.SttService;
import meetings.stt.service.model.SttResultDto;
import meetings.storage.config.StoragePaths;
import meetings.storage.entity.File;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.model.FileDto;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 세션 기반 회의록 문서 생성/조회 유스케이스의 구현체다.
 *
 * <p>호출자/맥락: {@link MinutesDocumentService} 계약을 소비하는 상위 계층이 문서 생성 또는 조회 시 호출한다.
 *
 * <p>책임:
 * <ul>
 *   <li>요청/권한 검증 후 세션 소유권을 확인한다.</li>
 *   <li>최신 회의록 스냅샷을 조립하고 페이지네이션/렌더링을 수행한다.</li>
 *   <li>storage 도메인의 {@code putFile}을 사용해 파일을 저장/교체하고 메타데이터를 upsert한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: generate 요청 -> 검증 -> snapshot 조립 -> 페이지 계산 -> PDF/DOCX/HWP 렌더 -> putFile 저장 -> DTO 반환
 *
 * <p>부작용: 파일 저장소 변경, minutes_documents 테이블 INSERT/UPDATE
 *
 * <p>아주 친절한 설명: 이 클래스는 문서 생성 오케스트레이터다.
 * 실제 본문 계산, 페이지 분할, 렌더링, 파일 저장은 각각 전담 컴포넌트에 위임하고
 * 여기서는 흐름과 트랜잭션 경계를 조합해 일관된 결과를 보장한다.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MinutesDocumentServiceImpl implements MinutesDocumentService {
    private final SessionRepository sessionRepository;
    private final SessionValidator sessionValidator;
    private final MinutesRepository minutesRepository;
    private final MinutesDocumentRepository minutesDocumentRepository;
    private final MinutesDocumentAccessValidator minutesDocumentAccessValidator;
    private final MinutesDocumentContextAssembler contextAssembler;
    private final DocumentSectionPlanAssembler sectionPlanAssembler;
    private final PdfPaginationEngine pdfPaginationEngine;
    private final MinutesPdfRenderer pdfRenderer;
    private final MinutesDocxRenderer docxRenderer;
    private final MinutesHwpRenderer hwpRenderer;
    private final FileStorageService fileStorageService;
    private final FileLifecycleService fileLifecycleService;
    private final StoragePaths storagePaths;
    private final SttService sttService;

    /**
     * 세션 문서를 생성하고 세션+포맷 단위로 저장(덮어쓰기 포함)한다.
     *
     * <p>호출자/맥락: 문서 내보내기 유스케이스의 핵심 진입점이다.
     *
     * <p>부작용: 로고 파일 조회, 문서 렌더링, 파일 저장/교체, 문서 메타데이터 저장이 발생한다.
     *
     * <p>반환값: 생성된 문서 메타데이터 DTO
     *
     * <p>아주 친절한 설명: 로고 로딩 실패는 문서 생성 전체를 막지 않도록 경고 로그만 남기고 진행한다.
     * 포맷이 같으면 기존 파일을 교체해 URL 계약을 안정적으로 유지한다.
     *
     * @param user 요청 사용자 컨텍스트
     * @param request 생성 요청 DTO
     * @return 생성 결과 DTO
     * @throws ClientException 요청/권한 검증에 실패할 때
     * @throws ResourceNotFoundException 세션 또는 저장된 파일 엔티티를 찾지 못할 때
     * @throws IllegalStateException 렌더링이 실패할 때
     */
    @Override
    @Transactional
    public MinutesDocumentResultDto generate(User user, MinutesDocumentGenerateRequestDto request) {
        validateGenerateRequest(user, request);

        Session session = requireOwnedSession(user, request.getSessionId());
        MinutesViewSnapshot snapshot = contextAssembler.assemble(user, session.getId());
        return generateForSnapshot(snapshot, request.getFormat());
    }

    /**
     * 세션과 포맷으로 기존 생성 문서 메타데이터를 조회한다.
     *
     * <p>호출자/맥락: 생성 후 재조회 또는 다운로드 링크 확인 시 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 조회된 문서 메타데이터 DTO
     *
     * <p>아주 친절한 설명: 조회 전에 세션 소유권을 먼저 확인해 다른 사용자의 문서 접근을 막는다.
     * 문서가 없는 경우 명확하게 not-found를 던져 호출자가 생성 여부를 판단할 수 있게 한다.
     *
     * @param user 요청 사용자
     * @param sessionId 조회 대상 세션 ID
     * @param format 조회 포맷
     * @return 조회 결과 DTO
     * @throws ClientException format 누락 또는 권한 검증 실패 시
     * @throws ResourceNotFoundException 세션 또는 문서가 없을 때
     */
    @Override
    @Transactional(readOnly = true)
    public MinutesDocumentResultDto getBySessionAndFormat(User user, Long sessionId, MinutesDocumentFormat format) {
        if (format == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "format is required");
        }
        requireOwnedSession(user, sessionId);

        MinutesDocument document = minutesDocumentRepository.findAvailableBySessionIdAndFormat(sessionId, format)
                .orElseThrow(() -> new ResourceNotFoundException("MinutesDocument", sessionId));

        return toResultDto(document);
    }

    @Override
    @Transactional
    public MinutesDocumentResultDto getOrCreateByMinutesId(User user, Long minutesId, MinutesDocumentFormat format) {
        if (format == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "format is required");
        }
        validateRenderedDocumentFormat(format);

        Minutes minutes = requireMinutesWithCompanyAccess(user, minutesId);
        Long sessionId = minutes.getSession().getId();

        MinutesDocument existing = minutesDocumentRepository.findBySessionIdAndFormat(sessionId, format)
                .orElse(null);
        if (existing != null) {
            Long existingFileId = existing.getFile() == null ? null : existing.getFile().getId();
            if (fileStorageService.existsFileInStorage(existingFileId)) {
                return toResultDto(existing);
            }
            log.warn(
                    "Missing physical file detected. Regenerating requested document. minutesId={}, sessionId={}, format={}, fileId={}, reason=missing_physical_file",
                    minutesId,
                    sessionId,
                    format,
                    existingFileId
            );
            MinutesViewSnapshot snapshot = contextAssembler.assembleFromMinutes(minutes);
            return generateForSnapshot(snapshot, format);
        }

        MinutesViewSnapshot snapshot = contextAssembler.assembleFromMinutes(minutes);
        try {
            return generateForSnapshot(snapshot, format);
        } catch (DataIntegrityViolationException e) {
            MinutesDocument concurrent = minutesDocumentRepository.findBySessionIdAndFormat(sessionId, format)
                    .orElseThrow(() -> e);
            log.warn(
                    "Concurrent document creation detected. Returning existing document. minutesId={}, sessionId={}, format={}, documentId={}",
                    minutesId,
                    sessionId,
                    format,
                    concurrent.getId()
            );
            return toResultDto(concurrent);
        }
    }

    @Override
    @Transactional
    public MinutesDocumentResultDto getOrCreateTranscriptSourceByMinutesId(User user, Long minutesId) {
        Minutes minutes = requireMinutesWithCompanyAccess(user, minutesId);
        Long sessionId = minutes.getSession().getId();

        MinutesDocument existing = minutesDocumentRepository.findBySessionIdAndFormat(
                sessionId,
                MinutesDocumentFormat.TXT
        ).orElse(null);
        if (existing != null) {
            Long existingFileId = existing.getFile() == null ? null : existing.getFile().getId();
            if (fileStorageService.existsFileInStorage(existingFileId)) {
                if (!minutesId.equals(existing.getMinutesId())) {
                    existing.updateReference(minutesId, existing.getFile());
                    existing = minutesDocumentRepository.saveAndFlush(existing);
                }
                return toResultDto(existing);
            }
            log.warn(
                    "Missing transcript source file detected. Regenerating. minutesId={}, sessionId={}, fileId={}",
                    minutesId,
                    sessionId,
                    existingFileId
            );
        }

        SttResultDto sttResult = sttService.getSessionSttResult(sessionId, user.getId());
        String transcriptText = sttResult.getFullText();
        if (transcriptText == null || transcriptText.isBlank()) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "Transcript source is empty. minutesId=%s".formatted(minutesId));
        }

        RenderedDocument rendered = RenderedDocument.builder()
                .fileName("minutes-%d-transcript.txt".formatted(minutesId))
                .mimeType(MinutesDocumentFormat.TXT.getMimeType())
                .content(transcriptText.getBytes(StandardCharsets.UTF_8))
                .build();
        MinutesViewSnapshot sourceSnapshot = MinutesViewSnapshot.builder()
                .sessionId(sessionId)
                .minutesId(minutesId)
                .build();
        MinutesDocument document = persistGeneratedDocument(sourceSnapshot, MinutesDocumentFormat.TXT, rendered);
        return toResultDto(document);
    }

    @Override
    @Transactional
    public MinutesDocumentResultDto putByMinutesId(User user, Long minutesId, MinutesDocumentFormat format) {
        if (format == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "format is required");
        }
        validateRenderedDocumentFormat(format);

        Minutes minutes = requireMinutesWithCompanyAccess(user, minutesId);
        MinutesViewSnapshot snapshot = contextAssembler.assembleFromMinutes(minutes);
        return generateForSnapshot(snapshot, format);
    }

    @Override
    @Transactional
    public List<MinutesDocumentResultDto> putAllByMinutesId(User user, Long minutesId) {
        Minutes minutes = requireMinutesWithCompanyAccess(user, minutesId);
        MinutesViewSnapshot snapshot = contextAssembler.assembleFromMinutes(minutes);

        return MinutesDocumentFormat.documentBundleFormats().stream()
                .map(format -> generateForSnapshot(snapshot, format))
                .toList();
    }

    private MinutesDocumentResultDto generateForSnapshot(
            MinutesViewSnapshot snapshot,
            MinutesDocumentFormat format
    ) {
        LogoRenderSource logoSource = loadLogo(snapshot);
        RenderedDocument rendered = renderByFormat(format, snapshot, logoSource.bytes(), logoSource.mimeType());
        MinutesDocument minutesDocument = persistGeneratedDocument(snapshot, format, rendered);
        return toResultDto(minutesDocument);
    }

    /**
     * 렌더 결과를 storage에 저장하고 minutes_documents 레코드를 upsert한다.
     *
     * <p>호출자/맥락: {@link #generate(User, MinutesDocumentGenerateRequestDto)} 내부 저장 단계에서 호출한다.
     *
     * <p>데이터 흐름: 기존 문서 조회 -> putFile(교체/신규) -> File 엔티티 조회 -> MinutesDocument 생성/갱신 -> 저장
     *
     * <p>부작용: 파일 저장소 파일 생성/교체, minutes_documents INSERT/UPDATE
     *
     * <p>반환값: 저장 완료된 문서 엔티티
     *
     * <p>아주 친절한 설명: 핵심은 fileStorageService.saveFile이 아니라 putFile을 쓰는 점이다.
     * 기존 fileId를 넘기면 파일 교체가 일어나 session+format 슬롯을 동일하게 유지할 수 있다.
     *
     * @param snapshot 렌더 기준 스냅샷
     * @param format 생성 포맷
     * @param rendered 렌더 완료 문서
     * @return 저장된 문서 엔티티
     * @throws ResourceNotFoundException storage 저장 후 파일 엔티티를 찾지 못할 때
     */
    private MinutesDocument persistGeneratedDocument(
            MinutesViewSnapshot snapshot,
            MinutesDocumentFormat format,
            RenderedDocument rendered
    ) {
        MinutesDocument existing = minutesDocumentRepository.findBySessionIdAndFormatForUpdate(snapshot.getSessionId(), format)
                .orElse(null);

        Long existingFileId = existing == null ? null : existing.getFile().getId();
        String basePath = storagePaths.getMinutesDocumentPath(snapshot.getSessionId());
        MockMultipartFile file = new MockMultipartFile(
                rendered.getFileName(),
                rendered.getFileName(),
                rendered.getMimeType(),
                rendered.getContent()
        );

        FileDto stored = fileStorageService.putFile(existingFileId, file, basePath);
        File fileEntity = fileLifecycleService.requireAvailableFile(stored.getId(), "File");

        MinutesDocument document = existing;
        if (document == null) {
            document = MinutesDocument.builder()
                    .sessionId(snapshot.getSessionId())
                    .minutesId(snapshot.getMinutesId())
                    .format(format)
                    .file(fileEntity)
                    .build();
        } else {
            document.updateReference(snapshot.getMinutesId(), fileEntity);
        }
        try {
            return minutesDocumentRepository.saveAndFlush(document);
        } catch (DataIntegrityViolationException e) {
            if (existing != null) {
                throw e;
            }
            MinutesDocument concurrent = minutesDocumentRepository.findBySessionIdAndFormat(snapshot.getSessionId(), format)
                    .orElseThrow(() -> e);
            log.warn(
                    "Concurrent upsert detected while persisting document. Returning existing row. sessionId={}, minutesId={}, format={}, documentId={}",
                    snapshot.getSessionId(),
                    snapshot.getMinutesId(),
                    format,
                    concurrent.getId()
            );
            return concurrent;
        }
    }

    /**
     * 요청 포맷에 맞는 렌더러를 선택해 문서를 생성한다.
     *
     * <p>호출자/맥락: generate 내부에서 포맷별 문서 모델을 선택할 때 호출된다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 포맷별 렌더 결과
     *
     * <p>아주 친절한 설명: 포맷 분기는 중앙에서 한 번만 수행해야 새 포맷 추가 시 변경 지점이 줄어든다.
     * 지원하지 않는 포맷은 BAD_REQUEST로 즉시 차단한다.
     *
     * @param format 렌더링 대상 포맷
     * @param snapshot 문서 스냅샷
     * @param logoBytes 로고 바이트
     * @param logoMimeType 로고 MIME 타입
     * @return 렌더링 결과
     * @throws ClientException 지원하지 않는 포맷이 들어올 때
     */
    private RenderedDocument renderByFormat(
            MinutesDocumentFormat format,
            MinutesViewSnapshot snapshot,
            byte[] logoBytes,
            String logoMimeType
    ) {
        if (MinutesDocumentFormat.PDF.equals(format)) {
            List<DocumentPageModel> pages = pdfPaginationEngine.paginate(snapshot);
            return pdfRenderer.render(snapshot, pages, logoBytes, logoMimeType, PdfRenderOptions.empty());
        }
        if (MinutesDocumentFormat.DOCX.equals(format)) {
            DocumentSectionPlan sectionPlan = sectionPlanAssembler.assemble(snapshot);
            return docxRenderer.render(snapshot, sectionPlan, logoBytes, logoMimeType);
        }
        if (MinutesDocumentFormat.HWP.equals(format)) {
            DocumentSectionPlan sectionPlan = sectionPlanAssembler.assemble(snapshot);
            return hwpRenderer.render(snapshot, sectionPlan, logoBytes, logoMimeType);
        }
        throw new ClientException(ErrorCode.BAD_REQUEST, "Unsupported format: " + format);
    }

    /**
     * 문서 엔티티를 외부 반환용 DTO로 변환한다.
     *
     * <p>호출자/맥락: generate/get 조회 경로에서 공통으로 사용된다.
     *
     * <p>데이터 흐름: entity(filePath 포함) -> mediaUrl 계산 -> result DTO 빌드
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 문서 응답 DTO
     *
     * <p>아주 친절한 설명: generatedAt은 updatedAt을 우선 사용해 "마지막 생성 시각" 의미를 보존한다.
     * 감사 필드가 비정상적으로 비어 있을 때만 현재 시각으로 보정한다.
     *
     * @param document 문서 엔티티
     * @return 응답 DTO
     */
    private MinutesDocumentResultDto toResultDto(MinutesDocument document) {
        File file = requireAvailableDocumentFile(document);
        String mediaUrl = fileStorageService.getMediaUrl(file.getFilePath());
        return MinutesDocumentResultDto.builder()
                .id(document.getId())
                .sessionId(document.getSessionId())
                .minutesId(document.getMinutesId())
                .format(document.getFormat())
                .fileId(file.getId())
                .filePath(file.getFilePath())
                .mediaUrl(mediaUrl)
                .generatedAt(document.getUpdatedAt() == null ? LocalDateTime.now() : document.getUpdatedAt())
                .build();
    }

    private File requireAvailableDocumentFile(MinutesDocument document) {
        File file = document.getFile();
        if (!fileLifecycleService.isAvailable(file)) {
            throw new ResourceNotFoundException("MinutesDocument", document.getSessionId());
        }
        return file;
    }

    /**
     * 세션 존재 여부와 사용자 소유권을 검증한 뒤 세션 엔티티를 반환한다.
     *
     * <p>호출자/맥락: generate/get 공통 검증 단계에서 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 검증된 세션 엔티티
     *
     * <p>아주 친절한 설명: userId, sessionId null 검사를 먼저 수행해 오류 메시지를 명확히 분리한다.
     * 그 다음 DB 조회와 소유권 검증을 순차 실행해 보안 실패 지점을 추적하기 쉽게 만든다.
     *
     * @param user 요청 사용자
     * @param sessionId 세션 ID
     * @return 검증된 세션 엔티티
     * @throws ClientException 사용자 정보나 sessionId가 누락되었을 때
     * @throws ResourceNotFoundException 세션이 존재하지 않을 때
     */
    private Session requireOwnedSession(User user, Long sessionId) {
        if (user == null || user.getId() == null) {
            throw new ClientException(ErrorCode.UNAUTHORIZED, "User context is required");
        }
        if (sessionId == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "sessionId is required");
        }
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session", sessionId));
        sessionValidator.validateSessionOwnership(session, user.getId());
        return session;
    }

    private Minutes requireMinutesWithCompanyAccess(User user, Long minutesId) {
        if (minutesId == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "minutesId is required");
        }
        Minutes minutes = minutesRepository.findById(minutesId)
                .orElseThrow(() -> new ResourceNotFoundException("Minutes", minutesId));
        minutesDocumentAccessValidator.validateCompanyAccess(user, minutes);
        return minutes;
    }

    private LogoRenderSource loadLogo(MinutesViewSnapshot snapshot) {
        if (snapshot.getLogoFileId() == null) {
            return new LogoRenderSource(null, null);
        }

        try {
            FileDto logoFile = fileStorageService.getFile(snapshot.getLogoFileId());
            String logoMimeType = determineContentType(logoFile.getExtension());
            Resource logoContent = fileStorageService.getFileContent(snapshot.getLogoFileId());
            try (InputStream inputStream = logoContent.getInputStream()) {
                return new LogoRenderSource(inputStream.readAllBytes(), logoMimeType);
            }
        } catch (IOException e) {
            log.warn("Logo load failed for document generation. sessionId={}, minutesId={}, logoFileId={}",
                    snapshot.getSessionId(), snapshot.getMinutesId(), snapshot.getLogoFileId(), e);
            return new LogoRenderSource(null, null);
        } catch (Exception e) {
            log.warn("Logo metadata load failed for document generation. sessionId={}, minutesId={}, logoFileId={}",
                    snapshot.getSessionId(), snapshot.getMinutesId(), snapshot.getLogoFileId(), e);
            return new LogoRenderSource(null, null);
        }
    }

    /**
     * 문서 생성 요청 객체의 필수 필드를 검증한다.
     *
     * <p>호출자/맥락: generate 진입 직후 선행 검증으로 호출된다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 반환값 없음
     *
     * <p>아주 친절한 설명: 검증 책임을 한 메서드로 분리하면 오류 메시지 일관성을 유지할 수 있다.
     * 특히 인증 누락과 입력 누락을 구분해 API 호출자가 빠르게 원인을 파악할 수 있게 한다.
     *
     * @param user 요청 사용자
     * @param request 생성 요청 DTO
     * @throws ClientException request/sessionId/format/user 컨텍스트가 누락되었을 때
     */
    private void validateGenerateRequest(User user, MinutesDocumentGenerateRequestDto request) {
        if (request == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "request is required");
        }
        if (request.getSessionId() == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "sessionId is required");
        }
        if (request.getFormat() == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "format is required");
        }
        validateRenderedDocumentFormat(request.getFormat());
        if (user == null || user.getId() == null) {
            throw new ClientException(ErrorCode.UNAUTHORIZED, "User context is required");
        }
    }

    private void validateRenderedDocumentFormat(MinutesDocumentFormat format) {
        if (MinutesDocumentFormat.TXT.equals(format)) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "Transcript source must be downloaded from transcript-source endpoint");
        }
    }

    /**
     * 파일 확장자로 로고 콘텐츠 타입을 추정한다.
     *
     * <p>호출자/맥락: storage 파일 메타에 MIME 타입이 없을 때 PDF/DOCX/HWP 렌더 입력 보정에 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 대응되는 MIME 타입, 알 수 없으면 application/octet-stream
     *
     * <p>아주 친절한 설명: 확장자 기반 추정은 완벽하지 않지만 렌더러 호환성을 높이는 실용적 보정책이다.
     * 인식하지 못하는 확장자는 범용 바이너리 타입으로 내려 안전하게 처리한다.
     *
     * @param extension 파일 확장자 문자열 (null 허용)
     * @return 추정 MIME 타입
     */
    private String determineContentType(String extension) {
        if (extension == null) {
            return "application/octet-stream";
        }
        String ext = extension.toLowerCase(Locale.ROOT);
        return switch (ext) {
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "gif" -> "image/gif";
            case "svg" -> "image/svg+xml";
            case "webp" -> "image/webp";
            case "bmp" -> "image/bmp";
            default -> "application/octet-stream";
        };
    }

    private record LogoRenderSource(byte[] bytes, String mimeType) {
    }
}
