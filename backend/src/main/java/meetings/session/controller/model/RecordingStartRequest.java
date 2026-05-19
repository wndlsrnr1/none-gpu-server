package meetings.session.controller.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RecordingStartRequest {

    private Long sessionId;
    private Boolean recoveryMode;
}
