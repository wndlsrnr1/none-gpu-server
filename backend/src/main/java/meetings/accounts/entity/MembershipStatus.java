package meetings.accounts.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Enum representing membership status in a company.
 * 
 * <p>
 * This enum defines the available statuses for a user's membership in a company.
 * The status determines whether the user can access company resources.
 */
@Getter
@RequiredArgsConstructor
public enum MembershipStatus {

    /**
     * Active status.
     * 
     * <p>
     * The user is actively using the company's services and has full access
     * to company resources.
     */
    ACTIVE("active"),

    /**
     * Left status.
     * 
     * <p>
     * The user has left the company but the membership record is retained
     * for historical purposes.
     */
    LEFT("left"),

    /**
     * Disabled status.
     * 
     * <p>
     * The user's membership has been disabled, typically due to policy
     * violations or administrative action.
     */
    DISABLED("disabled");

    /** String value of the membership status. */
    private final String value;
}

