package meetings.dashboard.service;

import meetings.dashboard.service.model.MyPageStatsDto;

/**
 * 대시보드(자기 자신 페이지) 통계 관련 서비스 인터페이스 / Service interface for dashboard (my-page) statistics.
 *
 * <p>
 * 맥락: 회사별 통합 통계 정보를 제공하며, 여러 도메인의 데이터를 취합하여 사용자에게 대시보드 정보를 제공합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>도메인 간 데이터 취합 및 오케스트레이션</li>
 *   <li>회사 단위의 통계 정보(이용시간, 회의수 등) 계산 서비스 정의</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> DashboardService -> Sub-domain Services (Wallet, Session, etc.)
 *
 * <p>
 * 부작용: 통계 데이터 집계 수행
 */
public interface DashboardService {

    /**
     * Returns aggregated statistics for the company's my-page.
     *
     * @param companyId Company ID (must not be null)
     * @return MyPageStatsDto
     */
    MyPageStatsDto getMyPageStats(Long companyId);
}
