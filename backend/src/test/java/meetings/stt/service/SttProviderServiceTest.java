package meetings.stt.service;

import meetings.stt.entity.SttProvider;
import meetings.stt.repository.SttProviderRepository;
import meetings.stt.service.model.SttProviderDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test class for SttProviderService.
 * 
 * <p>
 * This test class contains integration tests for SttProviderService that test
 * database configuration retrieval and default value fallback.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses real database (H2 in-memory for testing)</li>
 * <li>Tests database configuration retrieval</li>
 * <li>Tests default value fallback when no DB config exists</li>
 * <li>Tests active/inactive provider filtering</li>
 * </ul>
 * 
 * <p>
 * Test environment:
 * <ul>
 * <li>{@code @SpringBootTest}: Loads full application context</li>
 * <li>{@code @ActiveProfiles("test")}: Uses test profile</li>
 * <li>{@code @Transactional}: Rolls back after each test</li>
 * </ul>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class SttProviderServiceTest {

    @Autowired
    private SttProviderService sttProviderService;

    @Autowired
    private SttProviderRepository sttProviderRepository;

    /**
     * Prepares common data used by all test methods.
     * 
     * <p>
     * This method is automatically called before each test method.
     * Clears any existing test data.
     */
    @BeforeEach
    public void setUp() {
        // Clear any existing providers for clean test state
        sttProviderRepository.deleteAll();
    }

    /**
     * Tests that getActiveProvider returns database configuration when active provider exists.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: SttProvider entity exists in database with isActive=true</li>
     * <li><strong>When</strong>: Call getActiveProvider("weble")</li>
     * <li><strong>Then</strong>: Verify that database configuration is returned</li>
     * </ol>
     * 
     * <p>
     * Validation items:
     * <ul>
     * <li>SttProviderDto is returned (not null)</li>
     * <li>URL matches database value</li>
     * <li>SecretKey matches database value</li>
     * </ul>
     */
    @Test
    void testGetActiveProvider_WithDatabaseConfig() {
        // Given: Active provider exists in database
        SttProvider provider = SttProvider.builder()
                .name("Weble STT")
                .sttProvider("weble")
                .url("https://custom.weble.or.kr/api/stt")
                .secretKey("test-secret-key")
                .isActive(true)
                .build();
        sttProviderRepository.save(provider);

        // When: Get active provider
        SttProviderDto result = sttProviderService.getActiveProvider("weble");

        // Then: Verify database configuration is returned
        assertThat(result).isNotNull();
        assertThat(result.getUrl()).isEqualTo("https://custom.weble.or.kr/api/stt");
        assertThat(result.getSecretKey()).isEqualTo("test-secret-key");
    }

    /**
     * Tests that getActiveProvider returns default weble configuration when no DB config exists.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: No SttProvider exists in database</li>
     * <li><strong>When</strong>: Call getActiveProvider("weble")</li>
     * <li><strong>Then</strong>: Verify that default weble configuration is returned</li>
     * </ol>
     * 
     * <p>
     * Validation items:
     * <ul>
     * <li>SttProviderDto is returned (not null)</li>
     * <li>URL is default weble URL</li>
     * <li>SecretKey is null (default)</li>
     * </ul>
     */
    @Test
    void testGetActiveProvider_WithoutDatabaseConfig_UsesDefault() {
        // Given: No provider exists in database

        // When: Get active provider
        SttProviderDto result = sttProviderService.getActiveProvider("weble");

        // Then: Verify default configuration is returned
        assertThat(result).isNotNull();
        assertThat(result.getUrl()).isEqualTo("https://example.com/ai/api/v1/stt-only/sync/file");
        assertThat(result.getSecretKey()).isNull();
    }

    /**
     * Tests that getActiveProvider ignores inactive providers.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: SttProvider exists but isActive=false</li>
     * <li><strong>When</strong>: Call getActiveProvider("weble")</li>
     * <li><strong>Then</strong>: Verify that default configuration is returned (not inactive provider)</li>
     * </ol>
     */
    @Test
    void testGetActiveProvider_InactiveProvider_Ignores() {
        // Given: Inactive provider exists in database
        SttProvider inactiveProvider = SttProvider.builder()
                .name("Weble STT")
                .sttProvider("weble")
                .url("https://inactive.weble.or.kr/api/stt")
                .secretKey("inactive-key")
                .isActive(false)
                .build();
        sttProviderRepository.save(inactiveProvider);

        // When: Get active provider
        SttProviderDto result = sttProviderService.getActiveProvider("weble");

        // Then: Verify default configuration is returned (inactive provider is ignored)
        assertThat(result).isNotNull();
        assertThat(result.getUrl()).isEqualTo("https://example.com/ai/api/v1/stt-only/sync/file");
        assertThat(result.getSecretKey()).isNull();
    }

    /**
     * Tests that getActiveProvider returns correct provider when multiple providers exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Multiple providers exist (active and inactive)</li>
     * <li><strong>When</strong>: Call getActiveProvider("weble")</li>
     * <li><strong>Then</strong>: Verify that only active provider is returned</li>
     * </ol>
     */
    @Test
    void testGetActiveProvider_MultipleProviders_ReturnsActive() {
        // Given: Multiple providers exist
        SttProvider inactiveProvider = SttProvider.builder()
                .name("Weble STT Inactive")
                .sttProvider("weble")
                .url("https://inactive.weble.or.kr/api/stt")
                .isActive(false)
                .build();
        sttProviderRepository.save(inactiveProvider);

        SttProvider activeProvider = SttProvider.builder()
                .name("Weble STT Active")
                .sttProvider("weble")
                .url("https://active.weble.or.kr/api/stt")
                .secretKey("active-key")
                .isActive(true)
                .build();
        sttProviderRepository.save(activeProvider);

        // When: Get active provider
        SttProviderDto result = sttProviderService.getActiveProvider("weble");

        // Then: Verify active provider is returned
        assertThat(result).isNotNull();
        assertThat(result.getUrl()).isEqualTo("https://active.weble.or.kr/api/stt");
        assertThat(result.getSecretKey()).isEqualTo("active-key");
    }
}
