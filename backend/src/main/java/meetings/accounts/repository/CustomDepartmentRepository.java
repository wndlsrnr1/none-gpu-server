package meetings.accounts.repository;

import meetings.accounts.entity.Department;

import java.util.Optional;

/**
 * Custom repository interface for Department entity with QueryDSL-based queries.
 * 
 * <p>
 * This interface defines custom query methods that cannot be expressed using
 * Spring Data JPA method naming conventions or simple @Query annotations.
 * These methods are implemented using QueryDSL for type-safe dynamic queries.
 * 
 * <p>
 * Implementation class: {@link CustomDepartmentRepositoryImpl}
 */
public interface CustomDepartmentRepository {

    /**
     * Finds a department by ID and company ID.
     * 
     * <p>
     * This method retrieves a department only if it belongs to the specified
     * company.
     * This ensures company ownership validation at the database level.
     * 
     * @param id        Department ID (must not be null)
     * @param companyId Company ID (must not be null)
     * @return Optional containing the department if found and belongs to the
     *         company, empty otherwise
     */
    Optional<Department> findByIdAndCompanyId(Long id, Long companyId);
}
