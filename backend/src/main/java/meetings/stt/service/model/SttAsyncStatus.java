package meetings.stt.service.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 외부 비동기 STT 작업 상태를 내부 표준으로 표현한다. / Internal enum for external async STT states.
 *
 * <p>
 * 호출자/맥락: `WebleSttAsyncClient`가 외부 상태 문자열을 내부 상태 enum으로 변환할 때 사용한다.
 * Minutes 비동기 파이프라인은 이 enum을 기준으로 재시도, 실패, 완료를 판단한다.
 *
 * <p>
 * 아주 친절한 설명: 외부 API 상태 문자열은 대소문자나 표기가 달라질 수 있다.
 * 그래서 `fromExternal`에서 안전하게 매핑하고, 모르는 값은 `UNKNOWN`으로 처리한다.
 */
@Getter
@RequiredArgsConstructor
public enum SttAsyncStatus {
    PENDING("pending"),
    UPLOADING("uploading"),
    UPLOADED("uploaded"),
    DOWNLOADING("downloading"),
    PROCESSING("processing"),
    PREPROCESSING("preprocessing"),
    TRANSCRIBING("transcribing"),
    DIARIZING("diarizing"),
    SUMMARIZING("summarizing"),
    COMPLETED("completed"),
    FAILED("failed"),
    UNKNOWN("unknown");

    private final String externalValue;

    /**
     * 외부 상태 문자열을 내부 enum으로 변환한다.
     *
     * <p>
     * 데이터 흐름: external status string -> enum lookup -> fallback UNKNOWN
     *
     * <p>
     * 아주 친절한 설명: 값이 비어 있거나 처음 보는 문자열이면 `UNKNOWN`으로 통일한다.
     * 이 규칙 덕분에 호출부에서 null 체크 대신 enum 기반 분기를 유지할 수 있다.
     *
     * @param value 외부 STT 제공자가 반환한 상태 문자열
     * @return 매핑된 내부 상태 enum (`UNKNOWN` 포함)
     */
    public static SttAsyncStatus fromExternal(String value) {
        if (value == null || value.isBlank()) {
            return UNKNOWN;
        }

        return Arrays.stream(values())
                .filter(status -> status.externalValue.equalsIgnoreCase(value))
                .findFirst()
                .orElse(UNKNOWN);
    }

    /**
     * 종료 상태(완료/실패) 여부를 반환한다.
     *
     * <p>
     * 호출자/맥락: polling 루프에서 다음 poll 예약 여부를 판단할 때 사용한다.
     *
     * <p>
     * 아주 친절한 설명: terminal이면 더 이상 상태가 진행되지 않으므로 poll을 멈춘다.
     *
     * @return `COMPLETED` 또는 `FAILED`이면 true
     */
    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED;
    }
}
