package meetings.accounts.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.repository.DepartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link DepartmentQueryService} 구현체.
 *
 * <p>DepartmentRepository를 통해 회사별 활성 부서 수를 조회합니다.
 */
@Service
@RequiredArgsConstructor
public class DepartmentQueryServiceImpl implements DepartmentQueryService {

    private final DepartmentRepository departmentRepository;

    /**
     * 회사별 활성 부서 개수를 조회합니다.
     *
     * <p>findByCompanyIdAndIsActiveTrue 결과 리스트의 size를 반환합니다.
     *
     * @param companyId 회사 ID (null이 아니어야 함)
     * @return 활성 부서 개수
     */
    @Override
    @Transactional(readOnly = true)
    public int countActiveDepartments(Long companyId) {
        return departmentRepository.findByCompanyIdAndIsActiveTrue(companyId).size();
    }
}
