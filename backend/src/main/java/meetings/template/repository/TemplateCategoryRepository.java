package meetings.template.repository;

import meetings.template.entity.TemplateCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TemplateCategoryRepository extends JpaRepository<TemplateCategory, Long> {

    boolean existsByCompanyIdAndName(Long companyId, String name);

    boolean existsByCompanyIdAndNameAndIdNot(Long companyId, String name, Long id);

    Optional<TemplateCategory> findByIdAndCompanyId(Long id, Long companyId);

    Page<TemplateCategory> findByCompanyId(Long companyId, Pageable pageable);
}
