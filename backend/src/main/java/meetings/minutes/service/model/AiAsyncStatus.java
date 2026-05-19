package meetings.minutes.service.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * Internal enum representing the states of external asynchronous AI jobs.
 *
 * <p>
 * Caller/Context: Used by {@code MinutesAsyncClient} implementations to map external status strings 
 * to internal status enums. The {@code MinutesAsyncPipelineService} uses this enum to determine 
 * transitions in the AI processing pipeline.
 *
 * <p>
 * Responsibilities:
 * <ul>
 *   <li>Define standard internal states for AI jobs</li>
 *   <li>Provide terminal state checks for polling loops</li>
 *   <li>Safe mapping from external status strings</li>
 * </ul>
 */
@Getter
@RequiredArgsConstructor
public enum AiAsyncStatus {
    /** Job is created but not yet submitted */
    PENDING("pending"),
    
    /** Job has been successfully submitted to the external provider */
    SUBMITTED("submitted"),
    
    /** Job is currently being processed by the external provider */
    PROCESSING("processing"),
    
    /** Job has finished successfully */
    COMPLETED("completed"),
    
    /** Job has failed */
    FAILED("failed"),
    
    /** Job status is unknown or unsupported */
    UNKNOWN("unknown");

    private final String externalValue;

    /**
     * Converts an external status string to its corresponding internal enum.
     *
     * <p>
     * Data Flow: external status string -> enum lookup -> fallback UNKNOWN
     *
     * @param value The status string returned by the external AI provider
     * @return The mapped internal status enum, or {@code UNKNOWN} if no match is found
     */
    public static AiAsyncStatus fromExternal(String value) {
        if (value == null || value.isBlank()) {
            return UNKNOWN;
        }

        return Arrays.stream(values())
                .filter(status -> status.externalValue.equalsIgnoreCase(value))
                .findFirst()
                .orElse(UNKNOWN);
    }

    /**
     * Checks if the status is a terminal state (COMPLETED or FAILED).
     *
     * <p>
     * Caller/Context: Used in polling loops to decide whether to continue polling or terminate.
     *
     * @return {@code true} if the status is {@code COMPLETED} or {@code FAILED}
     */
    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED;
    }
}
