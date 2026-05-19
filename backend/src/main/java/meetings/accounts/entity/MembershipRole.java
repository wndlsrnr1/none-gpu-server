package meetings.accounts.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Enum representing membership roles in a company.
 * 
 * <p>
 * This enum defines the available roles that a user can have within a company.
 * Each membership has one role, and permissions and features may vary depending
 * on the role.
 */
@Getter
@RequiredArgsConstructor
public enum MembershipRole {

    /**
     * Company administrator role.
     * 
     * <p>
     * Has the highest privileges within a company with access to all company
     * features and settings.
     */
    COMPANY_ADMIN("company_admin"),

    /**
     * Department administrator role.
     * 
     * <p>
     * Has administrative privileges within a specific department.
     */
    DEPT_ADMIN("dept_admin"),

    /**
     * Department user role.
     * 
     * <p>
     * Regular user within a specific department.
     */
    DEPT_USER("dept_user"),

    /**
     * Company user role.
     * 
     * <p>
     * Regular user at the company level without department assignment.
     */
    COMPANY_USER("company_user");

    /** String value of the membership role. */
    private final String value;
}
