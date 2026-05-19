package meetings.minutes.repository;

import meetings.minutes.entity.VendorConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * AI 벤더 설정(VendorConfig)을 위한 리포지토리 인터페이스.
 * 
 * <p>
 * 맥락: Google Vertex AI 등 외부 AI 서비스 연동을 위한 인증 및 설정 정보를 관리한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>설정 별칭(alias)을 통한 특정 벤더 설정 조회</li>
 *   <li>활성화된 모든 벤더 설정 목록 조회</li>
 * </ul>
 * 
 * <p>
 * 데이터 흐름: Service -> VendorConfigRepository -> DB (vendor_configs 테이블)
 */
@Repository
public interface VendorConfigRepository extends JpaRepository<VendorConfig, Long> {

    /**
     * 설정 별칭으로 벤더 설정을 조회한다.
     * 
     * @param configAlias 설정 별칭
     * @return 벤더 설정 정보 (Optional)
     */
    Optional<VendorConfig> findByConfigAlias(String configAlias);

    /**
     * 활성화된 모든 벤더 설정 목록을 조회한다.
     * 
     * @return 활성 벤더 설정 목록
     */
    List<VendorConfig> findAllByIsActiveTrue();

    long countByIsActiveTrue();

    List<VendorConfig> findTop5ByIsActiveFalseOrderByUpdatedAtDesc();
}
