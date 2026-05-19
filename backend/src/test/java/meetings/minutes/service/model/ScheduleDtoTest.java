package meetings.minutes.service.model;

import meetings.minutes.entity.MinutesSchedule;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduleDtoTest {

    @Test
    void shouldMapFromEntityCorrectly() {
        // Given
        LocalDateTime now = LocalDateTime.now();
        MinutesSchedule entity = MinutesSchedule.builder()
                .name("Test Schedule")
                .speaker("Speaker Name")
                .assignee("Assignee Name")
                .dueAt(now)
                .originText("Origin Text")
                .build();

        // When
        ScheduleDto dto = ScheduleDto.of(entity);

        // Then
        assertThat(dto.getName()).isEqualTo("Test Schedule");
        assertThat(dto.getSpeaker()).isEqualTo("Speaker Name");
        assertThat(dto.getAssignee()).isEqualTo("Assignee Name");
        assertThat(dto.getDueAt()).isEqualTo(now);
        assertThat(dto.getOriginText()).isEqualTo("Origin Text");
    }
}
