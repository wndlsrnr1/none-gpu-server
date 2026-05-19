package meetings.accounts.service;

import meetings.accounts.entity.Department;
import meetings.accounts.repository.DepartmentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link DepartmentQueryServiceImpl} 단위 테스트.
 *
 * <p>회사별 활성 부서 수: 부서가 있을 때 리스트 크기 반환, 없을 때 0 반환을 검증합니다.
 */
@DisplayName("DepartmentQueryService Tests")
@ExtendWith(MockitoExtension.class)
class DepartmentQueryServiceImplTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private DepartmentQueryServiceImpl departmentQueryService;

    /**
     * 활성 부서가 있으면 findByCompanyIdAndIsActiveTrue 결과 리스트의 크기를 반환하는지 검증합니다.
     */
    @Test
    @DisplayName("countActiveDepartments: returns list size when departments exist")
    void countActiveDepartments_ReturnsSize() {
        Long companyId = 1L;
        when(departmentRepository.findByCompanyIdAndIsActiveTrue(companyId))
                .thenReturn(List.of(mock(Department.class), mock(Department.class)));

        int result = departmentQueryService.countActiveDepartments(companyId);

        assertThat(result).isEqualTo(2);
    }

    /**
     * 활성 부서가 없으면 0을 반환하는지 검증합니다.
     */
    @Test
    @DisplayName("countActiveDepartments: returns 0 when no active departments")
    void countActiveDepartments_Empty() {
        Long companyId = 99L;
        when(departmentRepository.findByCompanyIdAndIsActiveTrue(companyId)).thenReturn(List.of());

        int result = departmentQueryService.countActiveDepartments(companyId);

        assertThat(result).isZero();
    }
}
