package meetings.storage.service;

import meetings.storage.service.model.FileDto;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Service interface for handling file storage-related business logic.
 * 
 * <p>
 * This interface defines the contract for file storage business operations such
 * as file saving, retrieval, and deletion.
 * Following Effective Java Item 20 principle, it uses interfaces to separate
 * contract from implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>File storage and retrieval from filesystem</li>
 * <li>File metadata management in database</li>
 * <li>Transaction management (ensuring data consistency between filesystem and
 * database)</li>
 * <li>File validation and business rules</li>
 * </ul>
 * 
 * <p>
 * This interface is used by other domain services (e.g., SessionService) that
 * need to store and manage files.
 * Implementation classes are automatically injected via Spring's dependency
 * injection.
 * 
 * <p>
 * Implementation classes use {@code @Service} and {@code @Transactional}
 * annotations
 * to perform transaction management.
 */
public interface FileStorageService {

    /**
     * Saves a file to storage.
     * 
     * <p>
     * This method receives a MultipartFile and file path, validates the file,
     * saves it to the filesystem, and stores its metadata in the database.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>File size must not exceed maximum allowed size</li>
     * <li>File extension must be in the allowed list</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If database save fails, the filesystem file is automatically cleaned
     * up</li>
     * <li>If filesystem save fails, no database record is created</li>
     * </ul>
     * 
     * @param file     MultipartFile to save (must not be null)
     * @param filePath File path where the file should be stored (must not be null)
     * @return FileDto containing saved file information
     * @throws meetings.common.exception.ClientException if validation fails
     * @throws meetings.common.exception.ServerException if file save operation
     *                                                   fails
     */
    FileDto saveFile(MultipartFile file, String filePath);

    /**
     * Retrieves file metadata by file ID.
     * 
     * <p>
     * This method retrieves file metadata from the database without loading the
     * file content.
     * 
     * @param fileId ID of the file to retrieve (must not be null)
     * @return FileDto containing file metadata
     * @throws meetings.common.exception.ClientException if file not found
     */
    FileDto getFile(Long fileId);

    /**
     * Retrieves file content as a Resource.
     * 
     * <p>
     * This method retrieves the actual file content from the filesystem and
     * returns it as a Spring Resource.
     * The caller is responsible for handling the Resource (e.g., streaming to
     * HTTP response).
     * 
     * @param fileId ID of the file to retrieve (must not be null)
     * @return Resource containing file content
     * @throws meetings.common.exception.ClientException if file not found
     * @throws meetings.common.exception.ServerException if file read operation
     *                                                   fails
     */
    Resource getFileContent(Long fileId);

    /**
     * Marks a file as deleted and schedules physical content cleanup.
     * 
     * <p>
     * This method keeps the database metadata row for referential integrity and
     * changes the file status to {@code DELETED}. Physical content deletion runs
     * after the surrounding transaction commits.
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If the transaction rolls back, physical deletion is skipped</li>
     * <li>If physical deletion fails after commit, the deleted status remains and
     * retention retry can clean it up later</li>
     * </ul>
     * 
     * @param fileId ID of the file to delete (must not be null)
     * @throws meetings.common.exception.ClientException if file not found
     * @throws meetings.common.exception.ServerException if file deletion
     *                                                   operation fails
     */
    void deleteFile(Long fileId);

    /**
     * Deletes only the physical file content for an existing file metadata row.
     *
     * <p>
     * This method is used after a file has already been marked as deleted, or by
     * retention retry jobs when a previous physical cleanup failed.
     *
     * @param fileId ID of the file whose physical content should be removed
     */
    void deleteDeletedFileContent(Long fileId);

    /**
     * Lists all files matching a path prefix.
     * 
     * <p>
     * This method retrieves all file metadata whose file path starts with the
     * given prefix.
     * 
     * @param pathPrefix Path prefix to search for (must not be null)
     * @return List of FileDto objects (empty list if no files exist)
     */
    List<FileDto> listFilesByPathPrefix(String pathPrefix);

    /**
     * Checks if a file exists.
     * 
     * <p>
     * This method checks if a file with the given ID exists in the database.
     * 
     * @param fileId ID of the file to check (must not be null)
     * @return true if file exists, false otherwise
     */
    Boolean existsFile(Long fileId);

    /**
     * 파일 메타데이터와 실제 저장소 파일의 동시 존재 여부를 확인한다.
     *
     * <p>반환 규칙:
     * <ul>
     * <li>DB 메타데이터가 없으면 false</li>
     * <li>DB 메타데이터는 있으나 실제 파일이 없으면 false</li>
     * <li>둘 다 존재하면 true</li>
     * </ul>
     *
     * @param fileId 확인할 파일 ID
     * @return 메타데이터/물리파일이 모두 존재하면 true
     */
    boolean existsFileInStorage(Long fileId);

    /**
     * Generates a media URL for a file path.
     * 
     * <p>
     * This method takes a file path (relative to storage root) and returns a media URL
     * that can be used to access the file via HTTP.
     * The URL format is: {mediaUrlPrefix}/{filePath}
     * Example: "/media/companies/1/templates/1/logos/logo.png"
     * 
     * @param filePath File path relative to storage root (may be null)
     * @return Media URL string, or null if filePath is null
     */
    String getMediaUrl(String filePath);

    /**
     * Returns the total size in bytes of audio files (SessionRecording→File) for a company.
     *
     * @param companyId Company ID (must not be null)
     * @return Total size in bytes (0 if none)
     */
    long getTotalAudioStorageBytes(Long companyId);

    /**
     * 기존 파일을 새 파일로 교체합니다.
     *
     * <p>
     * 이 메서드는 트랜잭션 내에서 실행되어야 합니다. 새 파일을 저장하고 트랜잭션이
     * 커밋된 후에만 기존 파일을 삭제합니다. 이를 통해 데이터 일관성을 보장합니다.
     *
     * <p>
     * 호출자/맥락:
     * <ul>
     * <li>회의 세션의 녹음 파일을 교체할 때 사용됩니다</li>
     * <li>템플릿 첨부 파일을 업데이트할 때 사용됩니다</li>
     * <li>서비스 계층에서 트랜잭션 내에서 호출되어야 합니다</li>
     * </ul>
     *
     * <p>
     * 책임:
     * <ul>
     * <li>새 파일을 지정된 경로에 저장 (UUID가 접두사로 추가된 파일명 사용)</li>
     * <li>기존 파일은 트랜잭션 커밋 후 비동기적으로 삭제</li>
     * <li>트랜잭션 컨텍스트 검증 (활성 트랜잭션 필요)</li>
     * </ul>
     *
     * <p>
     * 데이터 흐름: MultipartFile -> 파일 시스템 저장 -> DB 메타데이터 저장 ->
     * TransactionSynchronization 등록 -> 트랜잭션 커밋 후 기존 파일 삭제
     *
     * <p>
     * 부작용:
     * <ul>
     * <li>파일 시스템에 새 파일 저장</li>
     * <li>데이터베이스에 새 파일 메타데이터 저장</li>
     * <li>트랜잭션 커밋 후 기존 파일 시스템 및 DB 레코드 삭제</li>
     * </ul>
     *
     * <p>
     * 스레드 안전성: 이 메서드는 호출자의 트랜잭션에 참여하므로 스레드 안전합니다.
     * TransactionSynchronization은 트랜잭션당 한 번만 등록됩니다.
     *
     * <p>
     * 예외:
     * <ul>
     * <li>IllegalStateException: 활성 트랜잭션이 없는 경우</li>
     * <li>ClientException: 파일 검증 실패</li>
     * <li>ServerException: 파일 저장 실패</li>
     * </ul>
     *
     * <p>
     * 반환값: 새로 저장된 파일의 메타데이터를 담은 FileDto 객체
     *
     * <p>
     * 아주 친절한 설명:
     * <ul>
     * <li>putFile = "기존 파일을 새 파일로 교체"하는 기능입니다</li>
     * <li>파일명 앞에 UUID(고유 식별자)를 붙여 중복을 방지합니다 (예: abc123_file.pdf)</li>
     * <li>트랜잭션(Transaction)은 "모든 작업이 성공하거나 모두 실패하도록" 보장하는 메커니즘입니다</li>
     * <li>TransactionSynchronization은 "트랜잭션이 끝난 후에만 실행되는 작업"을 등록하는 방법입니다</li>
     * <li>왜 트랜잭션 후에 삭제하나요? -> 삭제가 먼저되면 DB 업데이트 실패 시 파일이 사라질 수 있어요!</li>
     * <li>CRITICAL 로그란? -> 매우 심각한 오류로, 운영자가 즉시 알아야 하는 문제입니다</li>
     * </ul>
     *
     * @param existingFileId 교체할 기존 파일 ID (null이면 새 파일만 저장)
     * @param newFile 새로 저장할 MultipartFile (null 불가)
     * @param basePath 파일을 저장할 기본 경로 (null 불가, 예: "sessions/123/")
     * @return 새로 저장된 파일 정보를 담은 FileDto
     * @throws IllegalStateException 활성 트랜잭션이 없는 경우
     * @throws meetings.common.exception.ClientException 파일 검증 실패
     * @throws meetings.common.exception.ServerException 파일 저장 실패
     */
    FileDto putFile(Long existingFileId, MultipartFile newFile, String basePath);
}
