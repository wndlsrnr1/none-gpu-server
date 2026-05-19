package meetings.session.controller.model;

import meetings.session.service.model.AudioUploadResultDto;
import meetings.session.service.model.SessionDto;
import meetings.storage.service.model.FileDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 오디오 파일 업로드 결과 응답을 위한 DTO.
 *
 * <p>
 * 맥락: 컨트롤러 계층에서 오디오 파일 업로드가 완료된 후, 생성/업데이트된 세션 정보와 파일 정보를 함께 반환할 때 사용.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>세션의 현재 상태 및 메타데이터 전달</li>
 *   <li>업로드된 파일의 식별 정보 및 저장 경로 전달</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service (AudioUploadResultDto) -> Controller (AudioUploadResponse) -> Client (JSON)
 *
 * <p>
 * 부작용: 없음
 *
 * Response DTO for audio upload endpoint.
 * 
 * <p>
 * This DTO is used in the controller layer when returning audio upload results.
 * Contains session information and file information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AudioUploadResponse {

    /** Session information. */
    private SessionInfo session;

    /** File information. */
    private FileInfo file;

    /**
     * Session information nested DTO.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SessionInfo {
        /** Session ID. */
        private Long id;

        /** Company ID that owns this session. */
        private Long companyId;

        /** User ID who created this session. */
        private Long createdById;

        /** Department ID this session belongs to (nullable). */
        private Long departmentId;

        /** Current session status. */
        private String status;

        /** Time when the session was created. */
        private java.time.LocalDateTime createdAt;

        /** Time when the session was last updated. */
        private java.time.LocalDateTime updatedAt;
    }

    /**
     * File information nested DTO.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FileInfo {
        /** File ID. */
        private Long id;

        /** Path to the file in storage. */
        private String filePath;

        /** File size in bytes. */
        private Long sizeBytes;

        /** File extension. */
        private String extension;

        /** Audio file duration in seconds. */
        private Long durationSec;

        /** File status. */
        private String status;

        /** Time when the file was created. */
        private java.time.LocalDateTime createdAt;

        /** Time when the file was last updated. */
        private java.time.LocalDateTime updatedAt;
    }

    /**
     * Creates an AudioUploadResponse from an AudioUploadResultDto.
     * 
     * @param resultDto AudioUploadResultDto from service layer (must not be null)
     * @return Created AudioUploadResponse
     */
    public static AudioUploadResponse of(AudioUploadResultDto resultDto) {
        if (resultDto == null) {
            return null;
        }

        SessionDto sessionDto = resultDto.getSession();
        FileDto fileDto = resultDto.getFile();

        SessionInfo sessionInfo = null;
        if (sessionDto != null) {
            sessionInfo = SessionInfo.builder()
                    .id(sessionDto.getId())
                    .companyId(sessionDto.getCompanyId())
                    .createdById(sessionDto.getCreatedById())
                    .departmentId(sessionDto.getDepartmentId())
                    .status(sessionDto.getStatus() != null ? sessionDto.getStatus().getValue() : null)
                    .createdAt(sessionDto.getCreatedAt())
                    .updatedAt(sessionDto.getUpdatedAt())
                    .build();
        }

        FileInfo fileInfo = null;
        if (fileDto != null) {
            fileInfo = FileInfo.builder()
                    .id(fileDto.getId())
                    .filePath(fileDto.getFilePath())
                    .sizeBytes(fileDto.getSizeBytes())
                    .extension(fileDto.getExtension())
                    .durationSec(fileDto.getDurationSec())
                    .status(fileDto.getStatus() != null ? fileDto.getStatus().name() : null)
                    .createdAt(fileDto.getCreatedAt())
                    .updatedAt(fileDto.getUpdatedAt())
                    .build();
        }

        return AudioUploadResponse.builder()
                .session(sessionInfo)
                .file(fileInfo)
                .build();
    }
}
