package meetings.accounts.repository;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.config.QueryDslConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test class for {@link CustomUserRepositoryImpl}.
 * 
 * <p>
 * This test class validates the custom repository implementation using an
 * actual
 * database (H2 in-memory for tests). It tests the null-safe condition building
 * logic to ensure no NullPointerException occurs when all filters are null.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses {@code @DataJpaTest} for JPA repository testing</li>
 * <li>Uses actual H2 in-memory database</li>
 * <li>Tests null-safe condition building with various filter combinations</li>
 * <li>Validates that no NullPointerException occurs</li>
 * </ul>
 * 
 * <p>
 * Test environment:
 * <ul>
 * <li>{@code @ActiveProfiles("test")}: Uses test profile with H2 database</li>
 * <li>{@code @DataJpaTest}: Configures JPA test slice</li>
 * <li>{@code @Import}: Imports CustomUserRepositoryImpl for testing</li>
 * <li>{@code @Transactional}: Each test runs in a transaction that is rolled
 * back</li>
 * </ul>
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(QueryDslConfig.class)
@Transactional
class CustomUserRepositoryImplTest {

        @Autowired
        private UserRepository userRepository;

        private User testUser1;
        private User testUser2;
        private User testUser3;

        /**
         * Prepares test data before each test method.
         * 
         * <p>
         * This method creates test users with different attributes to test various
         * filter combinations.
         */
        @BeforeEach
        void setUp() {
                // Create test users with different attributes
                testUser1 = User.builder()
                                .email("user1@example.com")
                                .username("User One")
                                .password("encodedPassword1")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                testUser1.setCreatedAt(LocalDateTime.now().minusDays(10));
                testUser1.setUpdatedAt(LocalDateTime.now().minusDays(5));

                testUser2 = User.builder()
                                .email("user2@example.com")
                                .username("User Two")
                                .password("encodedPassword2")
                                .type(UserType.ADMIN)
                                .isActive(false)
                                .build();
                testUser2.setCreatedAt(LocalDateTime.now().minusDays(5));
                testUser2.setUpdatedAt(LocalDateTime.now().minusDays(2));

                testUser3 = User.builder()
                                .email("admin@example.com")
                                .username("Admin User")
                                .password("encodedPassword3")
                                .type(UserType.ADMIN)
                                .isActive(true)
                                .build();
                testUser3.setCreatedAt(LocalDateTime.now().minusDays(3));
                testUser3.setUpdatedAt(LocalDateTime.now().minusDays(1));

                // Save test users
                List<User> users = List.of(testUser1, testUser2, testUser3);
                userRepository.saveAll(users);
                userRepository.flush();
        }

        /**
         * Tests that findAllWithFilters works correctly when all filters are null.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Test users exist in database</li>
         * <li><strong>When</strong>: Call findAllWithFilters with all null filters</li>
         * <li><strong>Then</strong>: All users are returned without
         * NullPointerException</li>
         * </ol>
         * 
         * <p>
         * This test validates that the null-safe condition building logic works
         * correctly when no filters are provided.
         */
        @Test
        void testFindAllWithFilters_AllNullFilters() {
                // Given: Test users exist (setUp)
                Pageable pageable = PageRequest.of(0, 10);

                // When: Find all with all null filters
                Page<User> result = userRepository.findAllWithFilters(
                                null, null, null, null, null, null, null, pageable);

                // Then: Verify all users are returned
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(3);
                assertThat(result.getTotalElements()).isEqualTo(3);
                assertThat(result.getTotalPages()).isEqualTo(1);
        }

        /**
         * Tests that findAllWithFilters works correctly when only keyword is null.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Test users exist in database</li>
         * <li><strong>When</strong>: Call findAllWithFilters with keyword null but
         * other
         * filters set</li>
         * <li><strong>Then</strong>: Filtered results are returned without
         * NullPointerException</li>
         * </ol>
         */
        @Test
        void testFindAllWithFilters_OnlyKeywordNull() {
                // Given: Test users exist (setUp)
                Pageable pageable = PageRequest.of(0, 10);

                // When: Find with keyword null but type filter set
                Page<User> result = userRepository.findAllWithFilters(
                                null, UserType.USER, null, null, null, null, null, pageable);

                // Then: Verify filtered results
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                assertThat(result.getContent().get(0).getType()).isEqualTo(UserType.USER);
        }

        /**
         * Tests that findAllWithFilters works correctly with empty keyword string.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Test users exist in database</li>
         * <li><strong>When</strong>: Call findAllWithFilters with empty string
         * keyword</li>
         * <li><strong>Then</strong>: Empty keyword is treated as null and all users are
         * returned</li>
         * </ol>
         */
        @Test
        void testFindAllWithFilters_EmptyKeyword() {
                // Given: Test users exist (setUp)
                Pageable pageable = PageRequest.of(0, 10);

                // When: Find with empty keyword
                Page<User> result = userRepository.findAllWithFilters(
                                "", null, null, null, null, null, null, pageable);

                // Then: Verify empty keyword is treated as null (all users returned)
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(3);
        }

        /**
         * Tests that findAllWithFilters works correctly with blank keyword string.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Test users exist in database</li>
         * <li><strong>When</strong>: Call findAllWithFilters with blank string
         * keyword</li>
         * <li><strong>Then</strong>: Blank keyword is treated as null and all users are
         * returned</li>
         * </ol>
         */
        @Test
        void testFindAllWithFilters_BlankKeyword() {
                // Given: Test users exist (setUp)
                Pageable pageable = PageRequest.of(0, 10);

                // When: Find with blank keyword
                Page<User> result = userRepository.findAllWithFilters(
                                "   ", null, null, null, null, null, null, pageable);

                // Then: Verify blank keyword is treated as null (all users returned)
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(3);
        }

        /**
         * Tests that findAllWithFilters works correctly with partial filters.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Test users exist in database</li>
         * <li><strong>When</strong>: Call findAllWithFilters with some filters null and
         * some set</li>
         * <li><strong>Then</strong>: Correctly filtered results are returned</li>
         * </ol>
         */
        @Test
        void testFindAllWithFilters_PartialFilters() {
                // Given: Test users exist (setUp)
                Pageable pageable = PageRequest.of(0, 10);

                // When: Find with partial filters (keyword and type set, others null)
                Page<User> result = userRepository.findAllWithFilters(
                                "user", UserType.USER, null, null, null, null, null, pageable);

                // Then: Verify filtered results
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                assertThat(result.getContent().get(0).getEmail()).contains("user");
                assertThat(result.getContent().get(0).getType()).isEqualTo(UserType.USER);
        }

        /**
         * Tests that findAllWithFilters works correctly with isActive filter only.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Test users exist in database</li>
         * <li><strong>When</strong>: Call findAllWithFilters with only isActive
         * filter</li>
         * <li><strong>Then</strong>: Only active users are returned</li>
         * </ol>
         */
        @Test
        void testFindAllWithFilters_OnlyIsActiveFilter() {
                // Given: Test users exist (setUp)
                Pageable pageable = PageRequest.of(0, 10);

                // When: Find with only isActive filter
                Page<User> result = userRepository.findAllWithFilters(
                                null, null, true, null, null, null, null, pageable);

                // Then: Verify only active users are returned
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(2);
                assertThat(result.getContent()).allMatch(User::getIsActive);
        }

        /**
         * Tests that findAllWithFilters works correctly with date range filters only.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Test users exist in database</li>
         * <li><strong>When</strong>: Call findAllWithFilters with only createdAt
         * range</li>
         * <li><strong>Then</strong>: Users within date range are returned</li>
         * </ol>
         */
        @Test
        void testFindAllWithFilters_OnlyDateRangeFilter() {
                // Given: Test users exist (setUp)
                Pageable pageable = PageRequest.of(0, 10);
                LocalDateTime from = LocalDateTime.now().minusDays(7);
                LocalDateTime to = LocalDateTime.now();

                // When: Find with only createdAt range filter
                Page<User> result = userRepository.findAllWithFilters(
                                null, null, null, from, to, null, null, pageable);

                // Then: Verify users within date range are returned
                assertThat(result).isNotNull();
                assertThat(result.getContent().size()).isGreaterThan(0);
                assertThat(result.getContent())
                                .allMatch(user -> !user.getCreatedAt().isBefore(from)
                                                && !user.getCreatedAt().isAfter(to));
        }
}
