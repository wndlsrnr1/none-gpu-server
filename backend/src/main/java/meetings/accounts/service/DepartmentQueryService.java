package meetings.accounts.service;

/**
 * 부서(department) 조회용 쿼리 서비스 인터페이스.
 *
 * <p>회사별 활성 부서 수 등 부서 관련 조회-only 연산을 정의합니다.
 */
public interface DepartmentQueryService {

    /**
     * 회사별 활성 부서(isActive=true) 개수를 반환합니다.
     *
     * @param companyId 회사 ID (null이 아니어야 함)
     * @return 활성 부서 개수
     */
    int countActiveDepartments(Long companyId);
}
