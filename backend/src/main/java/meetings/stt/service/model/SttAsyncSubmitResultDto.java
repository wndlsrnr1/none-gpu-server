package meetings.stt.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 비동기 STT 제출 결과 DTO이다. / Async STT submit result DTO.
 *
 * <p>
 * 호출자/맥락: `SttAsyncClient.submitAsyncJob`의 반환값으로 사용되며,
 * `MinutesAsyncPipelineServiceImpl.saveSubmitResult`에서 외부 job ID를 저장할 때 소비된다.
 *
 * <p>
 * 데이터 흐름: External Submit Response -> SttAsyncSubmitResultDto -> MinutesAsyncJob 저장
 *
 * <p>
 * 아주 친절한 설명: 이 DTO에서 가장 중요한 값은 `jobId`다.
 * 이 값이 있어야 scheduler가 polling을 이어갈 수 있다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SttAsyncSubmitResultDto {

    private String jobId;
    private SttAsyncStatus status;
    private String message;
    private Double timestamp;
}
