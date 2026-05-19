package meetings.accounts.repository;

import meetings.accounts.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository interface for company data access.
 * 
 * <p>
 * This interface defines database operations for the Company entity.
 * Spring Data JPA automatically generates the implementation for standard
 * methods.
 */
public interface CompanyRepository extends JpaRepository<Company, Long> {
}

