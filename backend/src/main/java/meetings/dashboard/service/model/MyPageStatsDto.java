package meetings.dashboard.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 자기 자신 페이지(대시보드) 통계 서비스 DTO / Service DTO for my-page (dashboard) statistics.
 *
 * <p>
 * 맥락: 서비스 계층에서 대시보드 통계 데이터를 전달하기 위해 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>도메인 간 취합된 통계 데이터 유지</li>
 *   <li>서비스 계층과 컨트롤러 계층 간의 데이터 교환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Sub-domain Services -> DashboardServiceImpl -> MyPageStatsDto -> DashboardController
 *
 * <p>
 * 부작용: 없음 (순수 데이터 전달 객체)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MyPageStatsDto {

    /** Total used credit minutes (1 credit = 1 minute). */
    private long totalUsedMinutes;

    /** Total meeting (session) count. */
    private long totalMeetingCount;

    /** Number of active departments. */
    private int activeDepartmentCount;

    /** Total audio file storage size in bytes. */
    private long totalAudioStorageBytes;

    /** Number of stored minutes (documents). */
    private long storedDocumentCount;
}
