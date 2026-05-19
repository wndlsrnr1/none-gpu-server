package meetings.accounts.utils;

import io.jsonwebtoken.Claims;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Test class for validating authentication object creation logic of
 * {@link JwtAuthenticationUtils}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the JWT authentication
 * utility class. It tests Authentication object creation from JWT claims.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without real JWT tokens</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates authentication object structure and content</li>
 * </ul>
 * 
 * <p>
 * Test environment:
 * <ul>
 * <li>Mock Claims objects to simulate JWT claims</li>
 * <li>Pure function testing without Spring context</li>
 * </ul>
 */
class JwtAuthenticationUtilsTest {

    private static final String TEST_EMAIL = "user@example.com";
    private static final String EXPECTED_ROLE = "ROLE_USER";

    /**
     * Tests the successful authentication object creation case.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid JWT claims with email subject</li>
     * <li><strong>When</strong>: Call createAuthentication() method</li>
     * <li><strong>Then</strong>: Verify that Authentication object is created
     * correctly</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Returned Authentication object is not null</li>
     * <li>Username (email) matches the claims subject</li>
     * <li>Default role (ROLE_USER) is assigned</li>
     * <li>Authentication is authenticated</li>
     * </ul>
     */
    @Test
    void testCreateAuthentication_Success() {
        // Given: Valid JWT claims with email subject
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(TEST_EMAIL);
        when(claims.get("type", String.class)).thenReturn("USER");

        // When: Create authentication object
        Authentication authentication = JwtAuthenticationUtils.createAuthentication(claims);

        // Then: Verify authentication object
        assertThat(authentication).isNotNull();
        assertThat(authentication.getName()).isEqualTo(TEST_EMAIL);
        assertThat(authentication.isAuthenticated()).isTrue();

        // Verify authorities
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        assertThat(authorities).hasSize(1);
        assertThat(authorities.iterator().next().getAuthority()).isEqualTo(EXPECTED_ROLE);
    }

    /**
     * Tests successful authentication object creation with ADMIN role.
     */
    @Test
    void testCreateAuthentication_Admin_Success() {
        // Given: Valid JWT claims with ADMIN type
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(TEST_EMAIL);
        when(claims.get("type", String.class)).thenReturn("ADMIN");

        // When: Create authentication object
        Authentication authentication = JwtAuthenticationUtils.createAuthentication(claims);

        // Then: Verify ADMIN role is assigned
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        assertThat(authorityNames(authorities)).containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
    }

    /**
     * Tests that an administrator entity exposes both administrator and user
     * authorities.
     */
    @Test
    void testUserAuthorities_AdminIncludesUserRole() {
        // Given: Administrator account entity
        User admin = User.builder()
                .email(TEST_EMAIL)
                .username("Admin User")
                .password("encoded")
                .type(UserType.ADMIN)
                .isActive(true)
                .build();

        // When: Read entity authorities
        Collection<? extends GrantedAuthority> authorities = admin.getAuthorities();

        // Then: Administrator includes user authority
        assertThat(authorityNames(authorities)).containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
    }

    /**
     * Tests the case when claims subject is null.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: JWT claims with null subject</li>
     * <li><strong>When</strong>: Call createAuthentication() method</li>
     * <li><strong>Then</strong>: Verify that IllegalArgumentException is
     * thrown</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>IllegalArgumentException is thrown because User.builder() requires
     * non-null username</li>
     * </ul>
     */
    @Test
    void testCreateAuthentication_NullSubject() {
        // Given: JWT claims with null subject
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(null);

        // When/Then: Create authentication object should throw exception
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> {
            JwtAuthenticationUtils.createAuthentication(claims);
        });
    }

    /**
     * Tests that default role is always assigned.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid JWT claims with email subject</li>
     * <li><strong>When</strong>: Call createAuthentication() method</li>
     * <li><strong>Then</strong>: Verify that default role ROLE_USER is
     * assigned</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Authorities contain exactly one authority</li>
     * <li>The authority is ROLE_USER</li>
     * </ul>
     */
    @Test
    void testCreateAuthentication_DefaultRole() {
        // Given: Valid JWT claims
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(TEST_EMAIL);

        // When: Create authentication object
        Authentication authentication = JwtAuthenticationUtils.createAuthentication(claims);

        // Then: Verify default role is assigned
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        assertThat(authorities).hasSize(1);
        GrantedAuthority authority = authorities.iterator().next();
        assertThat(authority.getAuthority()).isEqualTo(EXPECTED_ROLE);
    }

    /**
     * Tests that authentication principal contains UserDetails with correct
     * username.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid JWT claims with email subject</li>
     * <li><strong>When</strong>: Call createAuthentication() method</li>
     * <li><strong>Then</strong>: Verify that principal is UserDetails with correct
     * username</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Principal is instance of UserDetails</li>
     * <li>Principal username matches claims subject</li>
     * </ul>
     */
    @Test
    void testCreateAuthentication_PrincipalIsUserDetails() {
        // Given: Valid JWT claims
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(TEST_EMAIL);

        // When: Create authentication object
        Authentication authentication = JwtAuthenticationUtils.createAuthentication(claims);

        // Then: Verify principal is UserDetails
        assertThat(authentication.getPrincipal())
                .isInstanceOf(org.springframework.security.core.userdetails.UserDetails.class);
        org.springframework.security.core.userdetails.UserDetails userDetails = (org.springframework.security.core.userdetails.UserDetails) authentication
                .getPrincipal();
        assertThat(userDetails.getUsername()).isEqualTo(TEST_EMAIL);
    }

    private Set<String> authorityNames(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }
}
