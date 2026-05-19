package meetings.session.controller.model;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class RecoverySessionListResponse {

    private final List<RecoverySessionResponse> sessions;
}
