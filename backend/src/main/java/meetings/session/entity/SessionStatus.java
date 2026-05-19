package meetings.session.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 시스템 내 세션 상태를 정의하는 Enum.
 *
 * <p>
 * 맥락: 세션의 생성부터 종료, 처리 완료, 실패에 이르는 전체 라이프사이클 상태를 관리.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>세션의 현재 진행 단계(녹음 중, 일시정지, 업로드 중, 처리 중 등) 표현</li>
 *   <li>상태 전이(State Machine)의 기준값 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: SessionService/Worker -> Session.status 필드 업데이트
 *
 * <p>
 * 부작용: 없음 (상태 값 정의)
 *
 * Enum representing session status in the system.
 * 
 * <p>
 * This enum defines the available statuses for a recording session.
 * The status represents the current state of the session lifecycle from creation
 * to completion or failure.
 */
@Getter
@RequiredArgsConstructor
public enum SessionStatus {

    /**
     * Temporary created status.
     * 
     * <p>
     * Session ID is issued but the session is not yet started.
     * This status is used to secure a control key before actual recording begins.
     */
    TEMP_CREATED("temp_created"),

    /**
     * Recording status.
     * 
     * <p>
     * The session is currently recording audio.
     */
    RECORDING("recording"),

    /**
     * Paused status.
     * 
     * <p>
     * The recording is temporarily paused and can be resumed.
     */
    PAUSED("paused"),

    /**
     * Stop requested status.
     * 
     * <p>
     * A stop request has been received and is being processed.
     * This status helps absorb duplicate stop requests and concurrent requests.
     */
    STOP_REQUESTED("stop_requested"),

    /**
     * Stopped status.
     * 
     * <p>
     * Recording has been stopped and finalized.
     */
    STOPPED("stopped"),

    /**
     * Upload in progress status.
     * 
     * <p>
     * Audio file is currently being uploaded to storage.
     */
    UPLOAD_IN_PROGRESS("upload_in_progress"),

    /**
     * Upload completed status.
     * 
     * <p>
     * Audio file upload has been completed and the file path is confirmed.
     */
    UPLOAD_COMPLETED("upload_completed"),

    /**
     * Processing status.
     * 
     * <p>
     * Asynchronous processing (STT, summarization, minutes generation) is in progress.
     */
    PROCESSING("processing"),

    /**
     * Completed status.
     * 
     * <p>
     * All processing has been completed and results (minutes, reports) are ready.
     */
    COMPLETED("completed"),

    /**
     * Failed status.
     * 
     * <p>
     * An error occurred during processing. Error details are stored for tracking.
     */
    FAILED("failed"),

    /**
     * Cancelled status.
     * 
     * <p>
     * The session has been cancelled or discarded.
     */
    CANCELLED("cancelled");

    /** String value of the session status. */
    private final String value;
}

