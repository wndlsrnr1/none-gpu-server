package meetings.accounts.repository;

import meetings.accounts.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for department data access.
 * 
 * <p>
 * This interface defines database operations for the Department entity.
 * Spring Data JPA automatically generates the implementation for standard
 * methods.
 */
public interface DepartmentRepository extends JpaRepository<Department, Long>, CustomDepartmentRepository {

    /**
     * Finds all active departments for a given company.
     * 
     * @param companyId Company ID to search for (must not be null)
     * @return List of active departments for the company
     */
    List<Department> findByCompanyIdAndIsActiveTrue(Long companyId);

    /**
     * Finds a department by company ID and name.
     * 
     * <p>
     * This method is used to find a department by its name within a specific
     * company.
     * Used when creating templates with a department name string.
     * 
     * @param companyId Company ID to search for (must not be null)
     * @param name      Department name to search for (must not be null)
     * @return Optional containing Department if found, empty Optional otherwise
     */
    Optional<Department> findByCompanyIdAndName(Long companyId, String name);

    /**
     * Finds a department by ID and company ID.
     * 
     * <p>
     * This method retrieves a department only if it belongs to the specified
     * company.
     * This ensures company ownership validation at the database level.
     * 
     * <p>
     * Implementation is provided by {@link CustomDepartmentRepository}.
     * 
     * @param id        Department ID (must not be null)
     * @param companyId Company ID (must not be null)
     * @return Optional containing the department if found and belongs to the
     *         company, empty otherwise
     */
    // findByIdAndCompanyId is implemented in CustomDepartmentRepository
}
