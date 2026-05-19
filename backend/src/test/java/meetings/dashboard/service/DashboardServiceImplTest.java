package meetings.dashboard.service;

import meetings.dashboard.service.model.MyPageStatsDto;
import meetings.accounts.service.DepartmentQueryService;
import meetings.minutes.service.MinutesService;
import meetings.session.service.SessionService;
import meetings.storage.service.FileStorageService;
import meetings.wallet.service.WalletService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * {@link DashboardServiceImpl} 단위 테스트.
 *
 * <p>getMyPageStats: 5개 도메인 서비스에서 값을 모아 MyPageStatsDto로 반환하는지, 데이터가 없을 때 0들로 반환하는지 검증합니다.
 */
@DisplayName("Dashboard Service Tests")
@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {

    @Mock
    private WalletService walletService;

    @Mock
    private SessionService sessionService;

    @Mock
    private DepartmentQueryService departmentQueryService;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private MinutesService minutesService;

    @InjectMocks
    private DashboardServiceImpl dashboardService;

    /**
     * 각 도메인 서비스에서 stub한 값이 MyPageStatsDto에 그대로 반영되는지 검증합니다.
     */
    @Test
    @DisplayName("getMyPageStats: returns aggregated stats from all domains")
    void getMyPageStats_Success() {
        Long companyId = 1L;
        when(walletService.getTotalUsedCreditMinutes(companyId)).thenReturn(120L);
        when(sessionService.getSessionCountByCompany(companyId)).thenReturn(15L);
        when(departmentQueryService.countActiveDepartments(companyId)).thenReturn(2);
        when(fileStorageService.getTotalAudioStorageBytes(companyId)).thenReturn(104857600L);
        when(minutesService.getMinutesCountByCompany(companyId)).thenReturn(12L);

        MyPageStatsDto result = dashboardService.getMyPageStats(companyId);

        assertThat(result).isNotNull();
        assertThat(result.getTotalUsedMinutes()).isEqualTo(120L);
        assertThat(result.getTotalMeetingCount()).isEqualTo(15L);
        assertThat(result.getActiveDepartmentCount()).isEqualTo(2);
        assertThat(result.getTotalAudioStorageBytes()).isEqualTo(104857600L);
        assertThat(result.getStoredDocumentCount()).isEqualTo(12L);
    }

    /**
     * 데이터가 없을 때(각 서비스가 0 반환) 모든 필드가 0인 DTO가 반환되는지 검증합니다.
     */
    @Test
    @DisplayName("getMyPageStats: returns zeros when no data")
    void getMyPageStats_Empty() {
        Long companyId = 99L;
        when(walletService.getTotalUsedCreditMinutes(anyLong())).thenReturn(0L);
        when(sessionService.getSessionCountByCompany(anyLong())).thenReturn(0L);
        when(departmentQueryService.countActiveDepartments(anyLong())).thenReturn(0);
        when(fileStorageService.getTotalAudioStorageBytes(anyLong())).thenReturn(0L);
        when(minutesService.getMinutesCountByCompany(anyLong())).thenReturn(0L);

        MyPageStatsDto result = dashboardService.getMyPageStats(companyId);

        assertThat(result).isNotNull();
        assertThat(result.getTotalUsedMinutes()).isZero();
        assertThat(result.getTotalMeetingCount()).isZero();
        assertThat(result.getActiveDepartmentCount()).isZero();
        assertThat(result.getTotalAudioStorageBytes()).isZero();
        assertThat(result.getStoredDocumentCount()).isZero();
    }
}
