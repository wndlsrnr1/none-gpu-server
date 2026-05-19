package meetings.dashboard.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.dashboard.service.model.MyPageStatsDto;

/**
 * 자기 자신 페이지(대시보드) 통계 API 응답 DTO / API response DTO for my-page (dashboard) statistics.
 *
 * <p>
 * 맥락: 총 이용시간(분), 총 회의 횟수, 활성 부서 수, 총 오디오 저장 용량(바이트), 저장된 문서 수를 담습니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>HTTP 응답을 위한 데이터 구조 정의</li>
 *   <li>서비스 계층의 통계 DTO를 응답 형식으로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: MyPageStatsDto -> MyPageStatsResponse -> Client (JSON)
 *
 * <p>
 * 부작용: 없음 (단순 데이터 전달 객체)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "자기 자신 페이지 통계 / My-page statistics")
public class MyPageStatsResponse {

    /** 총 이용 시간(분). 1 credit = 1분. */
    @Schema(description = "총 이용 시간(분) / Total used minutes", example = "120")
    private long totalUsedMinutes;

    /** 총 회의(세션) 횟수. */
    @Schema(description = "총 회의 횟수 / Total meeting count", example = "15")
    private long totalMeetingCount;

    /** 활성 부서(isActive=true) 개수. */
    @Schema(description = "활성 부서 수 / Active department count", example = "3")
    private int activeDepartmentCount;

    /** 총 오디오 파일 저장 용량(바이트). SessionRecording 경로 파일만 합산. */
    @Schema(description = "총 오디오 저장 용량(바이트) / Total audio storage bytes", example = "104857600")
    private long totalAudioStorageBytes;

    /** 저장된 회의록(Minutes) 문서 수. */
    @Schema(description = "저장된 문서 수 / Stored document count", example = "12")
    private long storedDocumentCount;

    /**
     * 서비스 DTO(MyPageStatsDto)를 HTTP 응답용 MyPageStatsResponse로 변환합니다.
     *
     * @param dto 서비스 DTO (null이 아니어야 함)
     * @return MyPageStatsResponse 인스턴스
     */
    public static MyPageStatsResponse of(MyPageStatsDto dto) {
        return MyPageStatsResponse.builder()
                .totalUsedMinutes(dto.getTotalUsedMinutes())
                .totalMeetingCount(dto.getTotalMeetingCount())
                .activeDepartmentCount(dto.getActiveDepartmentCount())
                .totalAudioStorageBytes(dto.getTotalAudioStorageBytes())
                .storedDocumentCount(dto.getStoredDocumentCount())
                .build();
    }
}
