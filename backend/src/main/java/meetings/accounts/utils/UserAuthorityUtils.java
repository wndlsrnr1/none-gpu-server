package meetings.accounts.utils;

import meetings.accounts.entity.UserType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

/**
 * Utility class that projects account user types into Spring Security roles.
 */
public final class UserAuthorityUtils {

    private static final String ROLE_PREFIX = "ROLE_";

    private UserAuthorityUtils() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    /**
     * Returns Spring Security authorities for a user type.
     *
     * @param userType Account user type
     * @return Authorities included by the user type
     */
    public static List<GrantedAuthority> authoritiesFor(UserType userType) {
        return rolesFor(userType).stream()
                .map(UserType::name)
                .map(roleName -> ROLE_PREFIX + roleName)
                .map(SimpleGrantedAuthority::new)
                .map(GrantedAuthority.class::cast)
                .toList();
    }

    /**
     * Returns Spring Security authorities for a user type claim value.
     *
     * @param typeName User type claim value
     * @return Authorities included by the user type claim
     */
    public static List<GrantedAuthority> authoritiesForTypeName(String typeName) {
        return authoritiesFor(UserType.fromNameOrDefault(typeName));
    }

    /**
     * Returns public user roles included by a user type.
     *
     * @param userType Account user type
     * @return User roles included by the account type
     */
    public static List<UserType> rolesFor(UserType userType) {
        UserType resolvedType = userType != null ? userType : UserType.USER;
        return resolvedType.includedUserTypes();
    }
}
