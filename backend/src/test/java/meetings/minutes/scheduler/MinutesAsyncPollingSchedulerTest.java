package meetings.minutes.scheduler;

import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.repository.MinutesAsyncJobRepository;
import meetings.minutes.service.MinutesAsyncPipelineService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinutesAsyncPollingSchedulerTest {

    @Mock
    private MinutesAsyncJobRepository minutesAsyncJobRepository;

    @Mock
    private MinutesAsyncPipelineService minutesAsyncPipelineService;

    @InjectMocks
    private MinutesAsyncPollingScheduler scheduler;

    @Test
    @DisplayName("pollPendingJobs polls each due running job")
    void pollPendingJobs_pollsEachDueRunningJob() {
        MinutesAsyncJob job1 = MinutesAsyncJob.builder()
                .sessionId(10L)
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();
        ReflectionTestUtils.setField(job1, "id", 1L);

        MinutesAsyncJob job2 = MinutesAsyncJob.builder()
                .sessionId(11L)
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();
        ReflectionTestUtils.setField(job2, "id", 2L);

        when(minutesAsyncJobRepository.findTop100ByStatusAndNextPollAtLessThanEqualOrderByNextPollAtAsc(
                eq(MinutesAsyncJobStatus.RUNNING),
                any(LocalDateTime.class)))
                .thenReturn(List.of(job1, job2));

        scheduler.pollPendingJobs();

        verify(minutesAsyncPipelineService, times(1)).pollJob(1L);
        verify(minutesAsyncPipelineService, times(1)).pollJob(2L);
    }

    @Test
    @DisplayName("pollPendingJobs continues processing when one job poll throws")
    void pollPendingJobs_continuesWhenSinglePollFails() {
        MinutesAsyncJob job1 = MinutesAsyncJob.builder()
                .sessionId(12L)
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();
        ReflectionTestUtils.setField(job1, "id", 3L);

        MinutesAsyncJob job2 = MinutesAsyncJob.builder()
                .sessionId(13L)
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();
        ReflectionTestUtils.setField(job2, "id", 4L);

        when(minutesAsyncJobRepository.findTop100ByStatusAndNextPollAtLessThanEqualOrderByNextPollAtAsc(
                eq(MinutesAsyncJobStatus.RUNNING),
                any(LocalDateTime.class)))
                .thenReturn(List.of(job1, job2));
        doThrow(new RuntimeException("temporary failure"))
                .when(minutesAsyncPipelineService).pollJob(3L);

        scheduler.pollPendingJobs();

        verify(minutesAsyncPipelineService, times(1)).pollJob(3L);
        verify(minutesAsyncPipelineService, times(1)).pollJob(4L);
    }

    @Test
    @DisplayName("pollPendingJobs does nothing when there are no due jobs")
    void pollPendingJobs_noDueJobs() {
        when(minutesAsyncJobRepository.findTop100ByStatusAndNextPollAtLessThanEqualOrderByNextPollAtAsc(
                eq(MinutesAsyncJobStatus.RUNNING),
                any(LocalDateTime.class)))
                .thenReturn(List.of());

        scheduler.pollPendingJobs();

        verify(minutesAsyncPipelineService, never()).pollJob(any());
    }
}
