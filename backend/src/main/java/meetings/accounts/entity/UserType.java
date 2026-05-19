package meetings.accounts.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * Enum representing user types in the system.
 * 
 * <p>
 * This enum defines the available user types in the system.
 * Each user has one type, and permissions and features may vary depending on
 * the type.
 */
@Getter
@RequiredArgsConstructor
public enum UserType {

    /**
     * Administrator type.
     * 
     * <p>
     * Has the highest privileges with access to all system features.
     */
    ADMIN("admin"),

    /**
     * User type.
     * 
     * <p>
     * Default user type that can use general reading and basic features.
     * Set as the default value during registration.
     */
    USER("user");

    /** String value of the user type. */
    private final String value;

    /**
     * Resolves a stored or tokenized user type name to the closest supported user
     * type.
     *
     * @param typeName User type name from persistence or JWT claims
     * @return ADMIN when the name is ADMIN, otherwise USER
     */
    public static UserType fromNameOrDefault(String typeName) {
        if (ADMIN.name().equals(typeName)) {
            return ADMIN;
        }

        return USER;
    }

    /**
     * Returns all user-level roles included by this account type.
     *
     * @return Included user types in lowest-to-highest privilege order
     */
    public List<UserType> includedUserTypes() {
        if (this == ADMIN) {
            return List.of(USER, ADMIN);
        }

        return List.of(USER);
    }
}
