package meetings.storage.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 시스템 내 파일의 상태를 정의하는 Enum.
 *
 * <p>
 * 맥락: 파일의 접근 가능 여부(가용/삭제)를 나타내며, 파일 엔티티의 상태 필드에서 사용.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>AVAILABLE: 파일이 접근 가능한 상태</li>
 *   <li>DELETED: 파일이 논리적으로 삭제된 상태</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: FileStorageService -> File.status 필드 업데이트
 *
 * <p>
 * 부작용: 없음
 *
 * Enum representing file status in the system.
 * 
 * <p>
 * This enum defines the available statuses for a file.
 * The status represents the current state of the file in the storage system.
 */
@Getter
@RequiredArgsConstructor
public enum FileStatus {

    /**
     * Available status.
     * 
     * <p>
     * The file is available and can be accessed.
     * This is the default status when a file is first created.
     */
    AVAILABLE("available"),

    /**
     * Deleted status.
     * 
     * <p>
     * The file has been marked as deleted.
     * The file may still exist in storage but is no longer accessible.
     */
    DELETED("deleted");

    /** String value of the file status. */
    private final String value;
}

