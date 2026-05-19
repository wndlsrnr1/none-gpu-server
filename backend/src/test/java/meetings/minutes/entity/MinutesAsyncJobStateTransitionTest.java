package meetings.minutes.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class MinutesAsyncJobStateTransitionTest {

    @Test
    @DisplayName("terminal state transition is applied only once")
    void terminalTransition_appliedOnlyOnce() {
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(2L)
                .meetingDateTime(LocalDateTime.of(2026, 2, 7, 10, 0))
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .build();

        boolean firstTransition = job.updateStatus(MinutesAsyncJobStatus.SUCCEEDED);
        boolean secondTransition = job.updateStatus(MinutesAsyncJobStatus.RUNNING);

        assertThat(firstTransition).isTrue();
        assertThat(secondTransition).isFalse();
        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(job.getCompletedAt()).isNotNull();
    }
}
