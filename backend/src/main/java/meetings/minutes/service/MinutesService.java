package meetings.minutes.service;

import meetings.accounts.entity.User;
import meetings.minutes.service.model.MinutesGenerationRequestDto;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.minutes.service.model.MinutesUpdateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

/**
 * Service interface for meeting minutes generation.
 * 
 * <p>
 * This interface defines the contract for minutes generation business
 * operations.
 * Following Effective Java Item 20 principle, it uses interfaces to separate
 * contract from implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Orchestrate data flow between repositories and external services</li>
 * <li>Transaction management (ensuring data consistency)</li>
 * <li>Delegate prompt building to MinutesPromptService</li>
 * <li>Convert entity to DTO for return</li>
 * </ul>
 */
public interface MinutesService {

    /**
     * Generates meeting minutes for a given session.
     * 
     * <p>
     * This method orchestrates the minutes generation process:
     * <ol>
     * <li>Fetches the session transcript via SttService</li>
     * <li>Retrieves active vendor configuration and prompt</li>
     * <li>Retrieves template by ID via TemplateQueryService</li>
     * <li>Builds AI request via MinutesPromptService</li>
     * <li>Calls AI client to generate content</li>
     * <li>Saves the generated minutes to repository</li>
     * </ol>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>Executes within a transaction</li>
     * <li>On error, all changes are rolled back</li>
     * </ul>
     *
     * @param request Request DTO containing session ID, template ID, and meeting
     *                date/time
     * @param user    User initiating the request (must not be null)
     * @return DTO containing generated minutes information
     * @throws meetings.common.exception.NotFoundException if session, template, or
     *                                                     config not found
     * @throws meetings.common.exception.ClientException   if transcript is empty or
     *                                                     user has no access
     */
    MinutesResultDto generateMinutes(User user, MinutesGenerationRequestDto request);

    /**
     * Retrieves meeting minutes by ID.
     * 
     * @param user User requesting the minutes
     * @param minutesId ID of the minutes to retrieve
     * @return DTO containing minutes information
     * @throws meetings.common.exception.NotFoundException if minutes not found
     */
    MinutesResultDto getMinutes(User user, Long minutesId);

    /**
     * Updates an existing meeting minutes.
     * 
     * @param user      User initiating the update request (must be an active member
     *                  of the minutes company)
     * @param minutesId ID of the minutes to update
     * @param request   DTO containing update information
     * @return DTO containing updated minutes information
     * @throws meetings.common.exception.NotFoundException if minutes not found
     * @throws meetings.common.exception.ClientException   if user has no permission
     */
    MinutesResultDto updateMinutes(User user, Long minutesId, MinutesUpdateRequestDto request);

    /**
     * Lists meeting minutes with filters and pagination.
     * 
     * <p>
     * This method retrieves a paginated list of minutes belonging to the user's
     * company.
     * Supports various filters and keyword search.
     * 
     * @param userId          User ID requesting the list (for company isolation)
     * @param keyword         Search keyword (optional)
     * @param meetingAtFrom   Meeting date range start (optional)
     * @param meetingAtTo     Meeting date range end (optional)
     * @param createdAtFrom   Creation date range start (optional)
     * @param createdAtTo     Creation date range end (optional)
     * @param updatedAtFrom   Update date range start (optional)
     * @param updatedAtTo     Update date range end (optional)
     * @param departmentName  Department name filter (optional)
     * @param templateName    Template name filter (optional)
     * @param createdById     Creator ID filter (optional)
     * @param categoryId      Template category ID filter (optional)
     * @param pageable        Pageable object for pagination and sorting
     * @return Page of MinutesResultDto
     * @throws meetings.common.exception.ClientException if user has no active
     *                                                   membership
     */
    Page<MinutesResultDto> list(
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
            Pageable pageable);

    /**
     * Updates the logo of an existing meeting minutes.
     *
     * <p>
     * This method replaces the logo file for a meeting minutes using the atomic
     * putFile operation.
     * The old logo file is scheduled for deletion after the transaction commits,
     * ensuring data consistency.
     *
     * <p>
     * 호출자/맥락: MinutesController에서 회의록 로고 업데이트 요청을 처리할 때 호출됩니다.
     * 
     * <p>
     * 책임:
     * <ul>
     * <li>회의록 존재 여부 확인 및 로드</li>
     * <li>회사 접근 권한 검증 (Same-company active member can update logo)</li>
 *      <li>putFile을 사용한 원자적 파일 교체</li>
 *      <li>logoFileId 업데이트</li>
 *      </ul>
     *
     * <p>
     * 데이터 흐름:
     * MultipartFile -> putFile(기존파일ID, 새파일, 경로) -> FileDto ->
     * Minutes.logoFileId 업데이트 -> Minutes 저장
     *
     * <p>
     * 부작용:
     * <ul>
     * <li>파일 시스템에 새 로고 저장</li>
     * <li>데이터베이스에 파일 메타데이터 저장</li>
     * <li>트랜잭션 커밋 후 기존 로고 파일 삭제 (TransactionSynchronization)</li>
     * </ul>
     *
     * <p>
     * 스레드 안전성: 이 메서드는 Spring의 @Transactional을 사용하여 스레드 안전합니다.
     *
     * <p>
     * 예외:
     * <ul>
     * <li>ResourceNotFoundException: 회의록이 존재하지 않는 경우</li>
     * <li>ClientException(FORBIDDEN): 다른 회사 사용자가 요청한 경우</li>
     * <li>ClientException: 파일 검증 실패</li>
     * <li>ServerException: 파일 저장 실패</li>
     * </ul>
     *
     * <p>
     * 반환값: 업데이트된 회의록 정보를 담은 MinutesResultDto 객체
     *
 * <p>
 * 아주 친절한 설명:
 * <ul>
 * <li>putFile = 기존 파일을 새 파일로 "교체"하는 기능입니다 (delete+save가 아님)</li>
 * <li>TransactionSynchronization: 트랜잭션이 성공적으로 끝난 후에만 삭제됩니다</li>
 * <li>왜 이게 중요할까요? DB 업데이트 실패했는데 파일만 삭제되면 데이터 불일치 발생!</li>
 * </ul>
     *
 * @param user      로고 업데이트를 요청한 사용자 (null 불가)
 * @param minutesId 회의록 ID (null 불가)
 * @param logoFile  새 로고 이미지 파일 (MultipartFile, null 불가)
 * @return 업데이트된 회의록 정보
     * @throws meetings.common.exception.ResourceNotFoundException 회의록이 존재하지 않을 때
     * @throws meetings.common.exception.ClientException 권한 없음 또는 파일 검증 실패
     */
    MinutesResultDto updateMinutesLogo(User user, Long minutesId, MultipartFile logoFile);

    /**
     * Deletes a meeting minutes.
     * 
     * <p>
     * This method deletes a minutes by its ID. Only minutes belonging to the
     * authenticated user's company can be deleted. When a minutes is deleted,
     * related MinutesSchedule entries are also removed (orphanRemoval=true).
     * Session, Template, and STT data are preserved.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>User must have an active membership</li>
     * <li>Minutes must exist</li>
     * <li>Minutes must belong to the user's company (via Session's Company)</li>
     * </ul>
     * 
     * <p>
     * Data preservation:
     * <ul>
     * <li>Session: Preserved (FK relationship, no cascade delete)</li>
     * <li>Template: Preserved (only templateName string reference, no entity
     * relationship)</li>
     * <li>STT Data: Preserved (connected to Session, not directly to Minutes)</li>
     * <li>MinutesSchedule: Automatically deleted (orphanRemoval=true)</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If an error occurs, all changes are automatically rolled back</li>
     * <li>On success, the minutes and related MinutesSchedule entries are
     * permanently deleted</li>
     * </ul>
     * 
     * @param user      User initiating the delete request (must not be null)
     * @param minutesId Minutes ID to delete (must not be null)
     * @throws meetings.common.exception.ResourceNotFoundException if minutes not
     *                                                             found
     * @throws meetings.common.exception.ClientException           if minutes
     *                                                             belongs to a
     *                                                             different
     *                                                             company or user
     *                                                             has no active
     *                                                             membership
     */
    void delete(User user, Long minutesId);

    /**
     * Returns the number of stored minutes (documents) for a company.
     *
     * @param companyId Company ID (must not be null)
     * @return Minutes count
     */
    long getMinutesCountByCompany(Long companyId);
}
