package meetings.session.service;

import meetings.session.service.model.AudioUploadResultDto;
import meetings.storage.service.model.FileDto;
import org.springframework.web.multipart.MultipartFile;

/**
 * 세션 관련 비즈니스 로직을 정의하는 서비스 인터페이스.
 *
 * <p>
 * 맥락: 세션의 생성, 검증, 오디오 파일 업로드 등 세션 도메인의 핵심 기능을 정의하며, Effective Java 아이템 20에 따라 인터페이스로 설계됨.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>세션 생성 및 조회 (getOrCreate)</li>
 *   <li>사용자 권한 및 소유권 검증</li>
 *   <li>오디오 파일 업로드 및 스토리지 연동 관리</li>
 *   <li>데이터 일관성을 위한 트랜잭션 경계 설정</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> SessionService -> ServiceImpl/Repositories
 *
 * <p>
 * 부작용: 구현체에 따라 DB 상태 변경 및 외부 스토리지(FileStorageService) 파일 저장 발생
 *
 * Service interface for handling session-related business logic.
 * 
 * <p>
 * This interface defines the contract for session business operations such as
 * session creation, validation, and audio file upload. Following Effective Java
 * Item 20 principle, it uses interfaces to separate contract from
 * implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Session creation and retrieval (getOrCreate)</li>
 * <li>Session validation (ownership and validity checks)</li>
 * <li>Audio file upload and storage</li>
 * <li>Transaction management</li>
 * <li>Data access through repositories</li>
 * </ul>
 * 
 * <p>
 * This interface is used by the controller layer, and implementation classes
 * access the database through repositories. Implementation classes are
 * automatically
 * injected via Spring's dependency injection.
 * 
 * <p>
 * Implementation classes use {@code @Service} and {@code @Transactional}
 * annotations to perform transaction management.
 */
public interface SessionService {

    /**
     * Uploads an audio file for a session.
     * 
     * <p>
     * This method handles audio file upload for a session. If sessionId is null
     * or empty, a new session is created. The file is saved using
     * FileStorageService
     * and linked to the session via SessionRecording.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>If sessionId is null or empty, a new session is created</li>
     * <li>If sessionId is provided, the session must exist and belong to the
     * user</li>
     * <li>User must have an active membership to create a session</li>
     * <li>File is saved using FileStorageService</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If an error occurs, all changes are automatically rolled back</li>
     * <li>On success, the session and file are saved</li>
     * </ul>
     * 
     * @param sessionId Session ID (may be null to create a new session)
     * @param audioFile Audio file to upload (must not be null)
     * @param userId    User ID who is uploading the file (must not be null)
     * @return AudioUploadResultDto containing session and file information
     * @throws meetings.common.exception.ClientException if session validation
     *                                                   fails,
     *                                                   user not found, or file
     *                                                   upload fails
     */
    AudioUploadResultDto uploadAudioFile(Long sessionId, MultipartFile audioFile, Long userId);

    /**
     * Retrieves audio file information for a session.
     * 
     * <p>
     * This method retrieves the audio file associated with a session. The session
     * must exist and belong to the user, and the user must be in the same company
     * as the session.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Session must exist and belong to the user</li>
     * <li>User must be in the same company as the session</li>
     * <li>SessionRecording must exist and have an associated file</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>Read-only transaction for data retrieval</li>
     * </ul>
     * 
     * @param sessionId Session ID to retrieve audio file for (must not be null)
     * @param userId    User ID who is requesting the file (must not be null)
     * @return FileDto containing audio file information
     * @throws meetings.common.exception.ClientException if session not found,
     *                                                   session
     *                                                   does not belong to the
     *                                                   user, or
     *                                                   audio file not found
     */
    FileDto getAudioFile(Long sessionId, Long userId);

    /**
     * Selects and returns the downloadable recording source for a session.
     *
     * <p>
     * The session must belong to the authenticated user's current company. When both
     * the uploaded audio file and the recording backup file exist, the longer source
     * is selected after normalizing missing or unreadable duration metadata.
     *
     * @param sessionId Session ID to download audio for (must not be null)
     * @param userId    User ID who is requesting the download (must not be null)
     * @return FileDto for the selected downloadable audio file
     */
    FileDto getDownloadAudioFile(Long sessionId, Long userId);

    /**
     * Returns the number of sessions (meetings) for a company.
     *
     * @param companyId Company ID (must not be null)
     * @return Session count
     */
    long getSessionCountByCompany(Long companyId);
}
