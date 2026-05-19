package meetings.e2e.bootstrap;

import meetings.e2e.support.BoundedPolling;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoundedPollingTest {

    @Test
    @DisplayName("Bounded polling returns when condition becomes true")
    void shouldReturnWhenConditionMatches() {
        AtomicInteger attempts = new AtomicInteger(0);

        Integer result = BoundedPolling.poll(
                "counter reaches three",
                Duration.ofSeconds(1),
                Duration.ofMillis(5),
                attempts::incrementAndGet,
                value -> value >= 3
        );

        assertThat(result).isEqualTo(3);
        assertThat(attempts.get()).isGreaterThanOrEqualTo(3);
    }

    @Test
    @DisplayName("Bounded polling rejects timeout longer than ten minutes")
    void shouldRejectTimeoutLongerThanTenMinutes() {
        assertThatThrownBy(() -> BoundedPolling.poll(
                "too-long timeout",
                Duration.ofMinutes(10).plusSeconds(1),
                Duration.ofMillis(10),
                () -> "value",
                value -> true
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("10 minutes");
    }

    @Test
    @DisplayName("Bounded polling timeout error includes diagnostics")
    void shouldIncludeDiagnosticsWhenTimeoutOccurs() {
        assertThatThrownBy(() -> BoundedPolling.poll(
                "always false condition",
                Duration.ofMillis(40),
                Duration.ofMillis(10),
                () -> "NOT_READY",
                value -> false
        )).isInstanceOf(AssertionError.class)
                .hasMessageContaining("always false condition")
                .hasMessageContaining("attempts=")
                .hasMessageContaining("lastValue=NOT_READY");
    }
}
