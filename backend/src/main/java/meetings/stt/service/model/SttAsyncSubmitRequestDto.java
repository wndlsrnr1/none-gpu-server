package meetings.stt.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 비동기 STT 제출 옵션 DTO이다. / Async STT submit option DTO.
 *
 * <p>
 * 호출자/맥락: `SttServiceImpl.submitSessionAudioAsync`에서 외부 STT 제출 시 옵션 파라미터를 전달할 때 사용한다.
 *
 * <p>
 * 아주 친절한 설명: 이 DTO는 STT 엔진 동작 방식을 정하는 설정 묶음이다.
 * 화자 분리, 모델 크기, 백엔드 종류 같은 값을 한 번에 전달한다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SttAsyncSubmitRequestDto {

    private String language;
    private Boolean enableDiarization;
    private Boolean enableSummary;
    private String modelSize;
    private String summaryModel;
    private Integer minSpeakers;
    private Integer maxSpeakers;
    private String whisperBackend;

    /**
     * 한국어 회의 기본값 기반의 제출 옵션을 생성한다.
     *
     * <p>
     * 사용 시점/목적: 호출부에서 별도 옵션이 없을 때 안정적인 기본값을 적용하기 위해 사용한다.
     *
     * <p>
     * 아주 친절한 설명: `defaultKo()`는 "회의록 기본 프리셋"이라고 생각하면 쉽다.
     * 필요 시 호출부에서 값만 덮어써서 사용할 수 있다.
     *
     * @return 한국어 STT 처리용 기본 옵션
     */
    public static SttAsyncSubmitRequestDto defaultKo() {
        return SttAsyncSubmitRequestDto.builder()
                .language("ko")
                .enableDiarization(true)
                .enableSummary(false)
                .modelSize("large-v2")
                .summaryModel("")
                .whisperBackend("faster-whisper")
                .build();
    }
}
