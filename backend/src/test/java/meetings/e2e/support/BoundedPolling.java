package meetings.e2e.support;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class BoundedPolling {

    private static final Duration MAX_TIMEOUT = Duration.ofMinutes(10);

    private BoundedPolling() {
    }

    public static <T> T poll(
            String description,
            Duration timeout,
            Duration interval,
            Supplier<T> supplier,
            Predicate<T> completionCondition
    ) {
        validate(description, timeout, interval, supplier, completionCondition);

        Instant startedAt = Instant.now();
        int attempts = 0;
        T lastValue = null;
        RuntimeException lastException = null;

        while (!isTimedOut(startedAt, timeout)) {
            attempts += 1;
            try {
                lastValue = supplier.get();
                if (completionCondition.test(lastValue)) {
                    return lastValue;
                }
            } catch (RuntimeException exception) {
                lastException = exception;
            }

            sleep(interval);
        }

        long elapsedMillis = Duration.between(startedAt, Instant.now()).toMillis();
        String diagnostics = "Polling timed out: description=" + description
                + ", timeoutMs=" + timeout.toMillis()
                + ", elapsedMs=" + elapsedMillis
                + ", intervalMs=" + interval.toMillis()
                + ", attempts=" + attempts
                + ", lastValue=" + String.valueOf(lastValue);

        if (lastException != null) {
            AssertionError timeoutError = new AssertionError(
                    diagnostics + ", lastException=" + lastException.getClass().getSimpleName()
                            + ":" + lastException.getMessage()
            );
            timeoutError.initCause(lastException);
            throw timeoutError;
        }

        throw new AssertionError(diagnostics);
    }

    private static <T> void validate(
            String description,
            Duration timeout,
            Duration interval,
            Supplier<T> supplier,
            Predicate<T> completionCondition
    ) {
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("description must not be blank.");
        }

        Objects.requireNonNull(timeout, "timeout must not be null.");
        Objects.requireNonNull(interval, "interval must not be null.");
        Objects.requireNonNull(supplier, "supplier must not be null.");
        Objects.requireNonNull(completionCondition, "completionCondition must not be null.");

        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("timeout must be positive.");
        }
        if (timeout.compareTo(MAX_TIMEOUT) > 0) {
            throw new IllegalArgumentException("timeout must be 10 minutes or less.");
        }
        if (interval.isZero() || interval.isNegative()) {
            throw new IllegalArgumentException("interval must be positive.");
        }
    }

    private static boolean isTimedOut(Instant startedAt, Duration timeout) {
        Duration elapsed = Duration.between(startedAt, Instant.now());
        return elapsed.compareTo(timeout) > 0;
    }

    private static void sleep(Duration interval) {
        try {
            Thread.sleep(interval.toMillis());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Polling interrupted while waiting.", exception);
        }
    }
}
