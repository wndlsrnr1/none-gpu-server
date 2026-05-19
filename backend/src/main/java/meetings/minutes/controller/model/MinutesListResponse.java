package meetings.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.service.model.MinutesResultDto;

import java.time.LocalDateTime;

/**
 * Response DTO for meeting minutes list view.
 * 
 * <p>
 * This DTO represents simplified minutes information suitable for list views.
 * Excludes heavy fields like fullContent, participants, schedules, etc.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MinutesListResponse {

    @Schema(description = "회의록 ID / Minutes ID", example = "1")
    private Long id;

    @Schema(description = "세션 ID / Session ID", example = "10")
    private Long sessionId;

    @Schema(description = "작성자 ID / Creator ID", example = "5")
    private Long createdById;

    @Schema(description = "회의 제목 / Meeting title", example = "주간 업무 보고")
    private String title;

    @Schema(description = "회의 요약 / Meeting summary", example = "이번 주 주요 업무 내용 공유 및 다음 주 계획 논의")
    private String summary;

    @Schema(description = "템플릿 이름 / Template name", example = "주간 회의")
    private String templateName;

    @Schema(description = "회의 일시 / Meeting date and time", example = "2024-03-20T10:00:00")
    private LocalDateTime meetingAt;

    @Schema(description = "녹음 길이(초) / Recording duration in seconds", example = "300")
    private Long durationSec;

    @Schema(description = "부서 이름 / Department name", example = "개발팀")
    private String departmentName;

    @Schema(description = "작성자 이름 / Author name", example = "홍길동")
    private String author;

    @Schema(description = "생성 일시 / Creation timestamp", example = "2024-03-20T11:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "수정 일시 / Last update timestamp", example = "2024-03-21T09:15:00")
    private LocalDateTime updatedAt;

    @Schema(description = "생성 문서 캐시 용량(바이트) / Generated document cache size in bytes", example = "1536")
    private Long documentSizeBytes;

    /**
     * Creates a MinutesListResponse from a service DTO.
     * 
     * @param dto Service DTO containing minutes information
     * @return MinutesListResponse instance
     */
    public static MinutesListResponse of(MinutesResultDto dto) {
        return MinutesListResponse.builder()
                .id(dto.getId())
                .sessionId(dto.getSessionId())
                .createdById(dto.getCreatedById())
                .title(dto.getTitle())
                .summary(dto.getSummary())
                .templateName(dto.getTemplateName())
                .meetingAt(dto.getMeetingAt())
                .durationSec(dto.getDurationSec())
                .departmentName(dto.getDepartmentName())
                .author(dto.getAuthor())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .documentSizeBytes(dto.getDocumentSizeBytes() == null ? 0L : dto.getDocumentSizeBytes())
                .build();
    }
}
