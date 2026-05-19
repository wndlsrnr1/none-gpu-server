package meetings.minutes.entity;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test class for {@link MinutesAsyncJob} entity.
 * 
 * <p>
 * This class tests the builder and field access of the MinutesAsyncJob entity.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Verify that the entity can be created using the builder pattern</li>
 * <li>Verify that all fields are correctly set and accessible</li>
 * <li>Verify default values for nullable fields</li>
 * </ul>
 */
class MinutesAsyncJobTest {

    /**
     * Tests the creation of a MinutesAsyncJob using the builder.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Session ID, Template ID, and statuses</li>
     * <li><strong>When</strong>: A MinutesAsyncJob is built using these values</li>
     * <li><strong>Then</strong>: Verify that the job's fields match the input values</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Session ID matches</li>
     * <li>Template ID matches</li>
     * <li>Statuses match</li>
     * <li>Error message is null by default</li>
     * <li>Minutes ID is null by default</li>
     * </ul>
     */
    @Test
    void createMinutesAsyncJob() {
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(2L)
                .status(MinutesAsyncJobStatus.PENDING)
                .sttStatus(MinutesAsyncJobStatus.PENDING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();

        assertThat(job.getSessionId()).isEqualTo(1L);
        assertThat(job.getTemplateId()).isEqualTo(2L);
        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.PENDING);
        assertThat(job.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.PENDING);
        assertThat(job.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.PENDING);
        assertThat(job.getErrorMessage()).isNull();
        assertThat(job.getMinutesId()).isNull();
    }
}
