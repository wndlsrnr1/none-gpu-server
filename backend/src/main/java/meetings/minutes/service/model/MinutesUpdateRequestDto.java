package meetings.minutes.service.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.common.document.DocumentSeparatorStyle;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 회의록 정보 수정을 위한 서비스 DTO.
 * 
 * <p>
 * 맥락: 사용자가 수정한 회의록 내용을 서비스 계층으로 전달하여 DB에 반영할 때 사용된다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>제목, 요약, 본문 등 기본 수정 정보 보관</li>
 *   <li>수정된 참석자 명단 및 일정 목록 포함</li>
 *   <li>커스텀 필드(additionalFieldsJson)의 변경 사항 포함</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MinutesUpdateRequestDto {
    private String title;
    private String summary;
    private String fullContent;
    
    private String templateName;
    private LocalDateTime meetingAt;
    
    private List<String> participants;
    private List<ScheduleUpdateRequestDto> schedules;
    
    private String departmentName;
    private String logPosition;
    private String author;
    private String companyHeaderCenterText;
    private DocumentSeparatorStyle documentSeparatorStyle;
    
    private String meetingOverview;
    private String meetingContent;
    private String remarks;
    private List<String> sectionOrders;
    private List<String> decisions;
    
    private JsonNode additionalFieldsJson;
}
