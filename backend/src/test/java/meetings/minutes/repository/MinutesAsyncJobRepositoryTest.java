package meetings.minutes.repository;

import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MinutesAsyncJobRepositoryTest {

    @Autowired
    private MinutesAsyncJobRepository minutesAsyncJobRepository;

    @Test
    @DisplayName("find jobs eligible for polling by status and nextPollAt")
    void findPollingTargets_returnsEligibleJobsOnly() {
        LocalDateTime now = LocalDateTime.now();

        MinutesAsyncJob eligible = MinutesAsyncJob.builder()
                .sessionId(10L)
                .templateId(100L)
                .meetingDateTime(now.minusMinutes(5))
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .nextPollAt(now.minusSeconds(1))
                .pollAttempts(1)
                .build();

        MinutesAsyncJob future = MinutesAsyncJob.builder()
                .sessionId(11L)
                .templateId(101L)
                .meetingDateTime(now.minusMinutes(5))
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .nextPollAt(now.plusMinutes(1))
                .pollAttempts(0)
                .build();

        MinutesAsyncJob terminal = MinutesAsyncJob.builder()
                .sessionId(12L)
                .templateId(102L)
                .meetingDateTime(now.minusMinutes(5))
                .status(MinutesAsyncJobStatus.SUCCEEDED)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .nextPollAt(now.minusSeconds(1))
                .pollAttempts(2)
                .build();

        minutesAsyncJobRepository.save(eligible);
        minutesAsyncJobRepository.save(future);
        minutesAsyncJobRepository.save(terminal);

        List<MinutesAsyncJob> pollTargets = minutesAsyncJobRepository
                .findTop100ByStatusAndNextPollAtLessThanEqualOrderByNextPollAtAsc(MinutesAsyncJobStatus.RUNNING, now);

        assertThat(pollTargets).hasSize(1);
        assertThat(pollTargets.get(0).getSessionId()).isEqualTo(10L);
    }
}
