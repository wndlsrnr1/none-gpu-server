package meetings.session.controller.model;

import meetings.storage.service.model.FileDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 오디오 파일 조회 응답을 위한 DTO.
 *
 * <p>
 * 맥락: 컨트롤러 계층에서 세션에 연결된 오디오 파일 정보를 클라이언트에 반환할 때 사용.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>오디오 파일의 경로, 크기, 확장자, 재생 시간 등 메타데이터 전달</li>
 *   <li>서비스 계층의 FileDto를 컨트롤러 응답 형식으로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service (FileDto) -> Controller (AudioFileResponse) -> Client (JSON)
 *
 * <p>
 * 부작용: 없음
 *
 * Response DTO for audio file retrieval endpoint.
 * 
 * <p>
 * This DTO is used in the controller layer when returning audio file information.
 * Contains file information for a session's audio file.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AudioFileResponse {

    /** File information. */
    private FileInfo file;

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
     * Creates an AudioFileResponse from a FileDto.
     * 
     * @param fileDto FileDto from service layer (must not be null)
     * @return Created AudioFileResponse
     */
    public static AudioFileResponse of(FileDto fileDto) {
        if (fileDto == null) {
            return null;
        }

        FileInfo fileInfo = FileInfo.builder()
                .id(fileDto.getId())
                .filePath(fileDto.getFilePath())
                .sizeBytes(fileDto.getSizeBytes())
                .extension(fileDto.getExtension())
                .durationSec(fileDto.getDurationSec())
                .status(fileDto.getStatus() != null ? fileDto.getStatus().name() : null)
                .createdAt(fileDto.getCreatedAt())
                .updatedAt(fileDto.getUpdatedAt())
                .build();

        return AudioFileResponse.builder()
                .file(fileInfo)
                .build();
    }
}
