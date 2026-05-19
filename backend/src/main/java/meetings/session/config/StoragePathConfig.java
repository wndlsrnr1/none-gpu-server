package meetings.session.config;

/**
 * 세션 관련 저장소 경로 설정을 담당하는 클래스.
 *
 * <p>
 * 맥락: 오디오 파일 등 세션 관련 리소스가 저장될 물리적/논리적 경로를 정의하고 관리.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>미디어 파일 저장 경로(path) 관리</li>
 *   <li>미디어 파일 접근 URL 관리</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: 설정 파일(Properties/YAML) -> StoragePathConfig -> 서비스 계층에서 경로 참조
 *
 * <p>
 * 부작용: 없음
 */
public class StoragePathConfig {
    // media path
    // media url
}
