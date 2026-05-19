package meetings.minutes.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.User;
import meetings.accounts.service.MembershipQueryService;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.common.exception.ServerException;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.model.MinutesGenerationResponse;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesDocument;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.entity.MinutesSchedule;
import meetings.minutes.entity.VendorConfig;
import meetings.minutes.repository.MinutesDocumentRepository;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.model.MinutesGenerationRequestDto;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.minutes.service.model.MinutesUpdateRequestDto;
import meetings.minutes.service.model.ScheduleUpdateRequestDto;
import meetings.minutes.validator.MinutesValidator;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.stt.service.SttService;
import meetings.stt.service.model.SttResultDto;
import meetings.storage.config.StoragePaths;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.model.FileDto;
import meetings.template.entity.MinutesTemplate;
import meetings.template.service.TemplateQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 회의록 생성/조회/수정/삭제 유스케이스를 오케스트레이션하는 서비스 구현체다.
 *
 * <p>호출자/맥락: 회의록 관련 API 계층이 본 서비스를 통해 도메인 작업을 수행한다.
 *
 * <p>책임:
 * <ul>
 *   <li>STT, 프롬프트, 템플릿, AI 서비스를 조합해 회의록 생성 흐름을 실행한다.</li>
 *   <li>회의록 조회/수정/삭제 트랜잭션 경계를 관리한다.</li>
 *   <li>회의록 삭제 시 연관 로고 파일/생성 문서 파일 정리로 orphan를 방지한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: 요청 DTO -> 도메인 서비스/리포지토리 호출 -> Minutes 저장/변경 -> 결과 DTO 반환
 *
 * <p>부작용: DB 변경, storage 파일 삭제/교체, 외부 AI 호출
 *
 * <p>아주 친절한 설명: 이 클래스는 "업무 흐름 연결자" 역할이다.
 * 핵심 도메인 연산은 각 전용 서비스에 위임하고, 여기서는 순서/검증/트랜잭션 일관성을 보장한다.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MinutesServiceImpl implements MinutesService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "title", "meetingAt", "createdAt", "updatedAt");

    // Domain Services
    private final SttService sttService;
    private final MinutesPromptService minutesPromptService;
    private final VendorConfigService vendorConfigService;
    private final TemplateQueryService templateQueryService;
    private final MinutesAiService minutesAiService;
    private final MembershipQueryService membershipQueryService;
    private final MinutesDocumentService minutesDocumentService;

    // Repositories
    private final MinutesRepository minutesRepository;
    private final MinutesDocumentRepository minutesDocumentRepository;
    private final SessionRepository sessionRepository;

    // Persistence Service (separate for proper transaction boundaries)
    private final MinutesPersistenceService minutesPersistenceService;

    // Storage Services (for file URL generation)
    private final FileStorageService fileStorageService;
    private final FileLifecycleService fileLifecycleService;
    private final StoragePaths storagePaths;
    private final MinutesValidator minutesValidator;

    /**
     * STT/프롬프트/템플릿/AI 파이프라인을 통해 회의록을 생성한다.
     *
     * <p>호출자/맥락: 회의록 자동 생성 요청 API의 핵심 진입점이다.
     *
     * <p>데이터 흐름: STT 조회 -> 프롬프트/설정/템플릿 조회 -> AI 생성 호출 -> persistence 서비스 저장
     *
     * <p>부작용: 외부 AI 호출, DB 저장(하위 서비스), 로그 기록
     *
     * <p>반환값: 생성 완료된 회의록 DTO
     *
     * <p>아주 친절한 설명: 느린 AI 호출 구간과 DB 트랜잭션 구간을 분리해 락 점유를 줄인다.
     * transcript가 비어 있으면 즉시 실패 처리해 불필요한 외부 호출 비용을 막는다.
     *
     * @param user 요청 사용자
     * @param request 생성 요청 DTO
     * @return 생성된 회의록 DTO
     * @throws ClientException transcript가 비어 있거나 요청값이 유효하지 않을 때
     */
    @Override
    public MinutesResultDto generateMinutes(User user, MinutesGenerationRequestDto request) {
        Long sessionId = request.getSessionId();
        Long templateId = request.getTemplateId();
        LocalDateTime meetingDateTime = request.getMeetingDateTime();

        log.info("Starting minutes generation for session: {}, user: {}, templateId: {}",
                sessionId, user.getId(), templateId);

        // Phase 1: Load data (no transaction needed, read-only operations)
        SttResultDto stt = sttService.getSessionSttResult(sessionId, user.getId());
        if (stt.getFullText() == null || stt.getFullText().isBlank()) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Transcript is empty");
        }
        String transcript = stt.getFullText();

        VendorConfig vendorConfig = vendorConfigService.getActiveConfig();
        MinutesTemplate template = templateQueryService.getTemplateById(templateId);

        // Phase 2: AI call (NO TRANSACTION - this is the slow part, 20-30 seconds)
        MinutesGenerationRequest aiRequest = minutesPromptService.createRequest(
                template, stt.getSegments(), vendorConfig, meetingDateTime);
        MinutesGenerationResponse aiResponse = minutesAiService.generate(vendorConfig, aiRequest);

        // Phase 3: Persist in a separate transaction (via separate service for proper
        // AOP proxy)
        return minutesPersistenceService.saveMinutes(user.getId(), sessionId, meetingDateTime, transcript, templateId,
                aiResponse);
    }

    /**
     * 회사 범위 필터를 적용해 회의록 목록을 페이징 조회한다.
     *
     * <p>호출자/맥락: 회의록 목록 화면/검색 화면의 백엔드 조회 경로다.
     *
     * <p>데이터 흐름: 사용자 회사 식별 -> 정렬 필드 검증 -> 리포지토리 필터 조회 -> DTO 변환
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 페이지 정보가 포함된 회의록 DTO 목록
     *
     * <p>아주 친절한 설명: 정렬 필드 화이트리스트 검증으로 임의 필드 정렬 요청을 차단한다.
     * 이 검증이 없으면 런타임 쿼리 오류나 의도치 않은 쿼리 계획 문제가 생길 수 있다.
     *
     * @param userId 조회 사용자 ID
     * @param keyword 검색 키워드
     * @param meetingAtFrom 회의일 시작 범위
     * @param meetingAtTo 회의일 종료 범위
     * @param createdAtFrom 생성일 시작 범위
     * @param createdAtTo 생성일 종료 범위
     * @param updatedAtFrom 수정일 시작 범위
     * @param updatedAtTo 수정일 종료 범위
     * @param departmentName 부서명 필터
     * @param templateName 템플릿명 필터
     * @param createdById 작성자 ID 필터
     * @param categoryId 템플릿 카테고리 ID 필터
     * @param pageable 페이지네이션/정렬 정보
     * @return 필터링된 회의록 페이지
     * @throws ClientException 허용되지 않은 정렬 필드가 요청될 때
     */
    @Override
    @Transactional(readOnly = true)
    public Page<MinutesResultDto> list(
            Long userId,
            String keyword,
            LocalDateTime meetingAtFrom,
            LocalDateTime meetingAtTo,
            LocalDateTime createdAtFrom,
            LocalDateTime createdAtTo,
            LocalDateTime updatedAtFrom,
            LocalDateTime updatedAtTo,
            String departmentName,
            String templateName,
            Long createdById,
            Long categoryId,
            Pageable pageable) {

        // 1. Get company ID from user
        Long companyId = membershipQueryService.getCompanyIdFromUser(userId);

        // 2. Validate sort fields
        validateSortFields(pageable);

        // 3. Find minutes with filters
        Page<Minutes> minutesPage = minutesRepository.findAllWithFilters(
                companyId,
                keyword,
                meetingAtFrom, meetingAtTo,
                createdAtFrom, createdAtTo,
                updatedAtFrom, updatedAtTo,
                departmentName,
                templateName,
                createdById,
                categoryId,
                pageable);

        List<Long> sessionIds = minutesPage.getContent().stream()
                .map(minutes -> minutes.getSession().getId())
                .distinct()
                .toList();
        Map<Long, Long> documentSizeBySessionId = sessionIds.isEmpty()
                ? Map.of()
                : minutesDocumentRepository.sumAvailableSizeBytesBySessionIds(sessionIds).stream()
                        .collect(Collectors.toMap(
                                MinutesDocumentRepository.SessionDocumentSizeProjection::getSessionId,
                                MinutesDocumentRepository.SessionDocumentSizeProjection::getSizeBytes
                        ));

        // 4. Convert to DTO
        return minutesPage.map(minutes -> MinutesResultDto.of(
                minutes,
                documentSizeBySessionId.getOrDefault(minutes.getSession().getId(), 0L)
        ));
    }

    private void validateSortFields(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return;
        }

        pageable.getSort().forEach(order -> {
            String field = order.getProperty();
            if (!ALLOWED_SORT_FIELDS.contains(field)) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Invalid sort field: %s. Allowed fields: %s".formatted(
                                field, ALLOWED_SORT_FIELDS));
            }
        });
    }

    /**
     * 단일 회의록을 조회하고 로고 URL을 보강해 반환한다.
     *
     * <p>호출자/맥락: 회의록 상세 화면 진입 시 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 로고 URL이 포함된 회의록 DTO
     *
     * <p>아주 친절한 설명: Minutes 엔티티에는 logoFileId만 저장되어 있으므로,
     * 실제 접근 가능한 media URL은 조회 시점에 storage 서비스를 통해 계산해 채운다.
     *
     * @param minutesId 조회 대상 회의록 ID
     * @return 회의록 상세 DTO
     * @throws ResourceNotFoundException 회의록이 존재하지 않을 때
     */
    @Override
    @Transactional(readOnly = true)
    public MinutesResultDto getMinutes(User user, Long minutesId) {
        Minutes minutes = minutesRepository.findById(minutesId)
                .orElseThrow(() -> new ResourceNotFoundException("Minutes", minutesId));
        validateMinutesCompanyAccess(user, minutes);
        MinutesResultDto dto = MinutesResultDto.of(minutes);

        if (minutes.getLogoFileId() != null) {
            fileLifecycleService.findAvailableFile(minutes.getLogoFileId())
                    .ifPresent(file -> dto.setLogoFileUrl(
                            fileStorageService.getMediaUrl(file.getFilePath())));
        }

        return dto;
    }

    /**
     * 회의록 본문/메타/일정을 수정한다.
     *
     * <p>호출자/맥락: 회의록 편집 저장 요청 시 사용한다.
     *
     * <p>데이터 흐름: minutes 조회 -> 회사 접근 권한 검증 -> 필드 반영 -> 일정 replace-all -> DTO 반환
     *
     * <p>부작용: minutes 및 schedules DB 변경
     *
     * <p>반환값: 수정된 회의록 DTO
     *
     * <p>아주 친절한 설명: 일정은 부분 수정이 아니라 replace-all 전략을 사용한다.
     * 이 방식은 단순하지만 요청에 일정 전체가 포함돼야 한다는 전제를 가진다.
     *
     * @param user 요청 사용자
     * @param minutesId 수정 대상 회의록 ID
     * @param request 수정 요청 DTO
     * @return 수정된 회의록 DTO
     * @throws ResourceNotFoundException 회의록이 없을 때
     * @throws ClientException 다른 회사 사용자가 수정을 시도할 때
     */
    @Override
    @Transactional
    public MinutesResultDto updateMinutes(User user, Long minutesId, MinutesUpdateRequestDto request) {
        Minutes minutes = minutesRepository.findById(minutesId)
                .orElseThrow(() -> new ResourceNotFoundException("Minutes", minutesId));
        validateMinutesCompanyAccess(user, minutes);

        updateMinutesFields(minutes, request);

        // Schedules - Replace all strategy
        if (request.getSchedules() != null) {
            // Clear existing schedules
            minutes.getSchedules().clear();

            // Add new schedules
            for (ScheduleUpdateRequestDto scheduleDto : request.getSchedules()) {
                MinutesSchedule schedule = MinutesSchedule.builder()
                        .name(scheduleDto.getName())
                        .dueAt(scheduleDto.getDueAt())
                        .speaker(scheduleDto.getSpeaker())
                        .assignee(scheduleDto.getAssignee())
                        .originText(scheduleDto.getOriginText())
                        .utteredAt(minutes.getMeetingAt()) // Use meeting time as default
                        .build();

                // If ID is provided, it might be a user expectation to update existing,
                // but replace-all strategy creates new entities.
                // We ignore the input ID for creation to avoid detached entity errors.

                minutes.addSchedule(schedule);
            }
        }

        MinutesResultDto result = MinutesResultDto.of(minutes);
        minutesDocumentService.putAllByMinutesId(user, minutes.getId());
        return result;
    }

    private void updateMinutesFields(Minutes minutes, MinutesUpdateRequestDto request) {
        // Basic fields
        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            minutes.setTitle(request.getTitle());
        }
        if (request.getSummary() != null && !request.getSummary().isBlank()) {
            minutes.setSummary(request.getSummary());
        }
        if (request.getFullContent() != null && !request.getFullContent().isBlank()) {
            minutes.setFullContent(request.getFullContent());
        }

        // Meta fields
        if (request.getTemplateName() != null && !request.getTemplateName().isBlank()) {
            minutes.setTemplateName(request.getTemplateName());
        }
        if (request.getMeetingAt() != null) {
            minutes.setMeetingAt(request.getMeetingAt());
        }
        if (request.getDepartmentName() != null && !request.getDepartmentName().isBlank()) {
            minutes.setDepartmentName(request.getDepartmentName());
        }
        if (request.getLogPosition() != null && !request.getLogPosition().isBlank()) {
            minutes.setLogPosition(request.getLogPosition());
        }
        if (request.getAuthor() != null && !request.getAuthor().isBlank()) {
            minutes.setAuthor(request.getAuthor());
        }
        if (request.getCompanyHeaderCenterText() != null) {
            minutes.setCompanyHeaderCenterText(request.getCompanyHeaderCenterText());
        }
        if (request.getDocumentSeparatorStyle() != null) {
            minutes.setDocumentSeparatorStyle(request.getDocumentSeparatorStyle());
        }
        if (request.getMeetingOverview() != null && !request.getMeetingOverview().isBlank()) {
            minutes.setMeetingOverview(request.getMeetingOverview());
        }
        if (request.getMeetingContent() != null && !request.getMeetingContent().isBlank()) {
            minutes.setMeetingContent(request.getMeetingContent());
        }
        if (request.getRemarks() != null && !request.getRemarks().isBlank()) {
            minutes.setRemarks(request.getRemarks());
        }

        // List fields - Empty list check not applied to allow clearing lists?
        // Requirement says "null or empty value should not update".
        // Assuming empty list means "do not update", not "clear".
        if (request.getParticipants() != null && !request.getParticipants().isEmpty()) {
            minutes.setParticipantsJson(request.getParticipants());
        }
        if (request.getDecisions() != null && !request.getDecisions().isEmpty()) {
            minutes.setDecisionsJson(request.getDecisions());
        }
        if (request.getSectionOrders() != null) {
            minutes.setSectionOrders(minutesValidator.validateSectionOrders(request.getSectionOrders()));
        }

        // Custom fields (JsonNode) - Check for empty object/array
        if (request.getAdditionalFieldsJson() != null && !request.getAdditionalFieldsJson().isEmpty()) {
            minutes.setAdditionalFieldsJson(request.getAdditionalFieldsJson());
        }
    }

    /**
     * 회의록과 연관된 스토리지 파일(로고/생성 문서)을 정리한 뒤 회의록을 삭제한다.
     *
     * <p>호출자/맥락: 회의록 삭제 API에서 사용자 요청 시 호출된다.
     *
     * <p>데이터 흐름: 권한 검증 -> 로고 파일 삭제 -> generated documents 삭제 -> minutes 엔티티 삭제
     *
     * <p>부작용: storage 파일 삭제, minutes_documents 레코드 삭제, minutes 레코드 삭제
     *
     * <p>반환값: 반환값 없음
     *
     * <p>아주 친절한 설명: 파일 삭제를 먼저 수행하는 이유는 DB만 지우고 파일이 남는 orphan를 막기 위해서다.
     * 중간 단계 실패 시 ServerException으로 트랜잭션을 중단해 부분 삭제 상태를 방지한다.
     *
     * @param user 삭제 요청 사용자
     * @param minutesId 삭제 대상 회의록 ID
     * @throws ResourceNotFoundException 회의록이 존재하지 않을 때
     * @throws ClientException 사용자 회사와 회의록 회사가 일치하지 않을 때
     * @throws ServerException 로고/문서 파일 삭제 중 오류가 발생할 때
     */
    @Override
    @Transactional
    public void delete(User user, Long minutesId) {
        log.info("Deleting minutes: {}, user: {}", minutesId, user.getId());

        // 1. Find minutes
        Minutes minutes = minutesRepository.findById(minutesId)
                .orElseThrow(() -> new ResourceNotFoundException("Minutes", minutesId));

        validateMinutesCompanyAccess(user, minutes);

        // 5. Delete logo file BEFORE deleting meeting record to prevent orphaned files
        Long logoFileId = minutes.getLogoFileId();
        if (logoFileId != null) {
            try {
                fileStorageService.deleteFile(logoFileId);
                log.debug("Deleted logo file before meeting deletion. minutesId={}, fileId={}", minutesId, logoFileId);
            } catch (Exception e) {
                log.error("Failed to delete logo file, aborting meeting deletion. minutesId={}, fileId={}",
                        minutesId, logoFileId, e);
                throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                        "Failed to delete associated logo file", e);
            }
        }

        // 6. Delete generated session documents before deleting files.
        // This prevents FK nullification/constraint issues on minutes_documents.file_id.
        List<MinutesDocument> generatedDocuments = minutesDocumentRepository.findAllByMinutesId(minutesId);
        List<Long> generatedDocumentFileIds = new ArrayList<>();

        try {
            for (MinutesDocument document : generatedDocuments) {
                if (MinutesDocumentFormat.TXT.equals(document.getFormat())) {
                    Minutes remainingMinutes = minutesRepository.findBySessionId(document.getSessionId()).stream()
                            .filter(candidate -> !minutesId.equals(candidate.getId()))
                            .max(Comparator
                                    .comparing(Minutes::getUpdatedAt,
                                            Comparator.nullsFirst(Comparator.naturalOrder()))
                                    .thenComparing(Minutes::getId,
                                            Comparator.nullsFirst(Comparator.naturalOrder())))
                            .orElse(null);
                    if (remainingMinutes != null) {
                        document.updateReference(remainingMinutes.getId(), document.getFile());
                        minutesDocumentRepository.saveAndFlush(document);
                        log.debug("Reassigned transcript source document before minutes deletion. deletedMinutesId={}, remainingMinutesId={}, documentId={}",
                                minutesId, remainingMinutes.getId(), document.getId());
                        continue;
                    }
                }

                Long generatedFileId = document.getFile().getId();
                generatedDocumentFileIds.add(generatedFileId);
                minutesDocumentRepository.delete(document);
                log.debug("Deleted generated document metadata. minutesId={}, documentId={}, fileId={}",
                        minutesId, document.getId(), generatedFileId);
            }

            // Force DB delete before file deletion to keep FK state consistent.
            minutesDocumentRepository.flush();
        } catch (Exception e) {
            log.error("Failed to delete generated document metadata, aborting minutes deletion. minutesId={}",
                    minutesId, e);
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to delete generated document metadata", e);
        }

        try {
            for (Long fileId : generatedDocumentFileIds) {
                fileStorageService.deleteFile(fileId);
                log.debug("Deleted generated document file. minutesId={}, fileId={}", minutesId, fileId);
            }
        } catch (Exception e) {
            log.error("Failed to delete generated document file, aborting minutes deletion. minutesId={}",
                    minutesId, e);
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to delete generated document file", e);
        }

        // 7. Delete minutes (MinutesSchedule will be automatically deleted due to
        // orphanRemoval=true)
        minutesRepository.delete(minutes);

        log.info("Successfully deleted minutes: {}, user: {}", minutesId, user.getId());
    }

    /**
     * 회의록 로고 파일을 storage에 저장(기존 파일 교체 포함)하고 회의록 참조를 갱신한다.
     *
     * <p>호출자/맥락: 회의록 수정 화면의 로고 업로드 동작에서 호출된다.
     *
     * <p>데이터 흐름: minutes 조회/권한 검증 -> putFile 저장 -> logoFileId 갱신 -> minutes 저장
     *
     * <p>부작용: storage 파일 생성/교체, minutes 레코드 업데이트
     *
     * <p>반환값: 로고 URL이 포함된 회의록 DTO
     *
     * <p>아주 친절한 설명: putFile을 사용해 이전 로고 파일을 자연스럽게 교체한다.
     * 이렇게 하면 파일 정리 누락 없이 항상 최신 logoFileId만 유지할 수 있다.
     *
     * @param user 요청 사용자
     * @param minutesId 로고를 갱신할 회의록 ID
     * @param logoFile 업로드된 로고 파일
     * @return 로고 갱신 결과 회의록 DTO
     * @throws ResourceNotFoundException 회의록이 없을 때
     * @throws ClientException 다른 회사 사용자가 수정을 시도할 때
     */
    @Override
    @Transactional
    public MinutesResultDto updateMinutesLogo(User user, Long minutesId, MultipartFile logoFile) {
        Minutes minutes = minutesRepository.findById(minutesId)
                .orElseThrow(() -> new ResourceNotFoundException("Minutes", minutesId));
        validateMinutesCompanyAccess(user, minutes);

        Long oldLogoFileId = minutes.getLogoFileId();
        String basePath = storagePaths.getMinutesLogoPath(minutesId);
        FileDto newLogoFile = fileStorageService.putFile(oldLogoFileId, logoFile, basePath);

        minutes.setLogoFileId(newLogoFile.getId());

        Minutes saved = minutesRepository.save(minutes);
        log.info("Updated logo for minutes. minutesId={}, oldFileId={}, newFileId={}",
                minutesId, oldLogoFileId, newLogoFile.getId());

        MinutesResultDto result = MinutesResultDto.of(saved);
        minutesDocumentService.putAllByMinutesId(user, saved.getId());
        return result;
    }

    /**
     * 회사에 속한 회의록 총 개수를 조회한다.
     *
     * <p>호출자/맥락: 대시보드 집계, 제한 정책 검증 등에서 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 회사 기준 회의록 건수
     *
     * <p>아주 친절한 설명: count 쿼리는 목록 조회보다 비용이 낮아 통계성 화면에 적합하다.
     * 단, 삭제/생성 트랜잭션 직후에는 커밋 시점에 따라 값이 달라질 수 있다.
     *
     * @param companyId 집계 대상 회사 ID
     * @return 회사 회의록 개수
     */
    @Override
    @Transactional(readOnly = true)
    public long getMinutesCountByCompany(Long companyId) {
        return minutesRepository.countByCompanyId(companyId);
    }

    private void validateMinutesCompanyAccess(User user, Minutes minutes) {
        Long userCompanyId = membershipQueryService.getCompanyIdFromUser(user.getId());
        Long minutesCompanyId = minutes.getSession().getCompany().getId();
        if (!userCompanyId.equals(minutesCompanyId)) {
            throw new ClientException(ErrorCode.FORBIDDEN,
                    "Only minutes belonging to the user's company can be accessed. minutesId=%s, userCompanyId=%s, minutesCompanyId=%s"
                            .formatted(minutes.getId(), userCompanyId, minutesCompanyId));
        }
    }
}
