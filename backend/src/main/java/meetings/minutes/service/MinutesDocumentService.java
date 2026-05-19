package meetings.minutes.service;

import meetings.accounts.entity.User;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.service.model.MinutesDocumentGenerateRequestDto;
import meetings.minutes.service.model.MinutesDocumentResultDto;

import java.util.List;

/**
 * 세션 기반 회의록 문서 생성/조회 유스케이스를 제공하는 서비스 계약이다.
 *
 * <p>호출자/맥락: 컨트롤러 외부 확장 포인트나 배치/이벤트 처리 계층에서 문서 생성 기능을 호출할 때 사용한다.
 *
 * <p>책임:
 * <ul>
 *   <li>세션 권한 검증을 전제로 문서 생성 프로세스를 시작한다.</li>
 *   <li>세션+포맷 단위 문서 메타데이터를 조회한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: 호출 계층 -> 서비스 구현체 -> 컨텍스트 조립/렌더/스토리지 저장 -> 결과 DTO 반환
 *
 * <p>부작용: {@code generate} 호출 시 파일 저장 및 DB 갱신이 발생한다.
 *
 * <p>아주 친절한 설명: 이 인터페이스는 "문서를 어떻게 생성하는지"보다 "무엇을 보장하는지"를 정의한다.
 * 구현체를 교체하더라도 입력과 결과 계약을 지키면 호출 코드는 바뀌지 않는다.
 */
public interface MinutesDocumentService {

    /**
     * 세션 기준 회의록 문서를 생성하고 세션+포맷 슬롯에 저장한다.
     *
     * <p>호출자/맥락: 문서 내보내기 요청이 발생했을 때 최초로 호출되는 진입점이다.
     *
     * <p>데이터 흐름: 사용자/요청 -> 검증 -> 스냅샷 조립 -> 페이지네이션 -> 렌더 -> storage 저장 -> DTO 반환
     *
     * <p>부작용: 파일 저장소 파일 생성/교체, {@code minutes_documents} 레코드 생성/갱신
     *
     * <p>반환값: 생성된 문서의 메타데이터 DTO
     *
     * <p>아주 친절한 설명: 같은 세션과 같은 포맷으로 다시 호출하면 새 슬롯이 생기지 않고 기존 슬롯이 덮어써진다.
     * 그래서 호출자는 "최신 문서 1개"를 안정적으로 참조할 수 있다.
     *
     * @param user 요청 사용자 컨텍스트 (권한 검증에 사용)
     * @param request 생성 요청 DTO (sessionId, format 포함)
     * @return 생성 완료된 문서 메타데이터
     * @throws meetings.common.exception.ClientException 요청값 또는 사용자 컨텍스트가 유효하지 않을 때
     * @throws meetings.common.exception.ResourceNotFoundException 세션 또는 파일 참조를 찾지 못할 때
     * @throws IllegalStateException 렌더러 실행 중 문서 생성이 실패할 때
     */
    MinutesDocumentResultDto generate(User user, MinutesDocumentGenerateRequestDto request);

    /**
     * 세션과 포맷으로 생성 문서 메타데이터를 조회한다.
     *
     * <p>호출자/맥락: 이미 생성된 문서 링크 재사용 또는 상태 확인 시 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 세션+포맷에 대응하는 문서 메타데이터 DTO
     *
     * <p>아주 친절한 설명: 이 메서드는 생성을 수행하지 않는다.
     * 문서가 없다면 구현체에서 not-found 예외를 던지므로 호출자는 생성 여부를 분기 처리할 수 있다.
     *
     * @param user 요청 사용자 컨텍스트 (세션 접근 권한 확인용)
     * @param sessionId 조회 대상 세션 ID
     * @param format 조회 대상 포맷
     * @return 조회된 문서 메타데이터
     * @throws meetings.common.exception.ClientException 포맷 또는 사용자 컨텍스트가 유효하지 않을 때
     * @throws meetings.common.exception.ResourceNotFoundException 세션 또는 문서가 없을 때
     */
    MinutesDocumentResultDto getBySessionAndFormat(User user, Long sessionId, MinutesDocumentFormat format);

    /**
     * minutesId 기준으로 문서를 조회하고 없으면 즉시 생성해서 반환한다.
     *
     * @param user 요청 사용자
     * @param minutesId 회의록 ID
     * @param format 문서 포맷
     * @return 조회 또는 생성된 문서 메타데이터
     */
    MinutesDocumentResultDto getOrCreateByMinutesId(User user, Long minutesId, MinutesDocumentFormat format);

    /**
     * minutesId 기준으로 세션 STT 원본 전사를 TXT 문서로 조회하고 없으면 생성한다.
     *
     * @param user 요청 사용자
     * @param minutesId 회의록 ID
     * @return 조회 또는 생성된 TXT 전사 원본 메타데이터
     */
    MinutesDocumentResultDto getOrCreateTranscriptSourceByMinutesId(User user, Long minutesId);

    /**
     * 현재 minutes 기준으로 요청 포맷 문서를 강제 재생성한다.
     *
     * @param user 요청 사용자
     * @param minutesId 회의록 ID
     * @param format 문서 포맷
     * @return 재생성된 문서 메타데이터
     */
    MinutesDocumentResultDto putByMinutesId(User user, Long minutesId, MinutesDocumentFormat format);

    /**
     * 현재 minutes 기준으로 PDF, DOCX, HWP 문서를 모두 강제 재생성한다.
     *
     * @param user 요청 사용자
     * @param minutesId 회의록 ID
     * @return 생성된 문서 메타데이터 목록(PDF, DOCX, HWP)
     */
    List<MinutesDocumentResultDto> putAllByMinutesId(User user, Long minutesId);
}
