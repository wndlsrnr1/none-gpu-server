package meetings.dashboard.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.service.DepartmentQueryService;
import meetings.dashboard.service.model.MyPageStatsDto;
import meetings.minutes.service.MinutesService;
import meetings.session.service.SessionService;
import meetings.storage.service.FileStorageService;
import meetings.wallet.service.WalletService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 대시보드(자기 자신 페이지) 통계 서비스 구현체 / Service implementation for dashboard (my-page) statistics.
 *
 * <p>
 * 맥락: Wallet, Session, Department, Storage, Minutes 각 도메인 서비스를 조합하여
 * 자기 자신 페이지 통계(총 이용시간, 회의 횟수, 활성 부서 수, 오디오 저장 용량, 저장 문서 수)를 만듭니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>도메인 간 서비스 호출 및 통계 데이터 취합</li>
 *   <li>읽기 전용 트랜잭션 내에서 데이터 정합성 보장</li>
 *   <li>각 하위 도메인 서비스의 호출 순서 및 방식 오케스트레이션</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> DashboardServiceImpl -> Domain Services (Wallet, Session, Department, Storage, Minutes) -> MyPageStatsDto
 *
 * <p>
 * 부작용: 각 도메인 서비스의 조회 메서드 호출
 */
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final WalletService walletService;
    private final SessionService sessionService;
    private final DepartmentQueryService departmentQueryService;
    private final FileStorageService fileStorageService;
    private final MinutesService minutesService;

    /**
     * 회사 ID에 대한 5가지 통계를 조회하여 MyPageStatsDto로 반환합니다.
     *
     * <p>
     * Wallet(이용분), Session(회의 수), Department(활성 부서 수), FileStorage(오디오 용량),
     * Minutes(저장 문서 수)를 각 서비스/쿼리에서 읽어 조합합니다.
     *
     * @param companyId 회사 ID (null이 아니어야 함)
     * @return 총 이용분, 회의 수, 활성 부서 수, 오디오 용량, 저장 문서 수를 담은 DTO
     */
    @Override
    @Transactional(readOnly = true)
    public MyPageStatsDto getMyPageStats(Long companyId) {
        long totalUsedMinutes = walletService.getTotalUsedCreditMinutes(companyId);
        long totalMeetingCount = sessionService.getSessionCountByCompany(companyId);
        int activeDepartmentCount = departmentQueryService.countActiveDepartments(companyId);
        long totalAudioStorageBytes = fileStorageService.getTotalAudioStorageBytes(companyId);
        long storedDocumentCount = minutesService.getMinutesCountByCompany(companyId);

        return MyPageStatsDto.builder()
                .totalUsedMinutes(totalUsedMinutes)
                .totalMeetingCount(totalMeetingCount)
                .activeDepartmentCount(activeDepartmentCount)
                .totalAudioStorageBytes(totalAudioStorageBytes)
                .storedDocumentCount(storedDocumentCount)
                .build();
    }
}
