package meetings.storage.config;

import java.nio.file.Path;

/**
 * storage 도메인 경로 규칙을 제공하는 불변 값 객체다.
 *
 * <p>호출자/맥락: {@code FileStorageService}, minutes/template 서비스가 파일 저장 기본 경로를 계산할 때 사용한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>정규화된 루트 Path 보관</li>
 *   <li>도메인별 상대 경로 규칙(logo, minutes-document) 제공</li>
 * </ul>
 *
 * <p>데이터 흐름: StorageConfig -> StoragePaths 생성 -> 서비스 계층 경로 생성 -> FileStorageService 저장
 *
 * <p>부작용: 없음
 *
 * <p>반환값: record 값 객체이며 반환값 없음
 *
 * <p>아주 친절한 설명: 경로 문자열을 서비스마다 직접 조합하면 오탈자와 규칙 불일치가 쉽게 생긴다.
 * 이 객체를 공통 사용하면 파일 저장 위치 규칙을 중앙에서 통제할 수 있다.
 */
public record StoragePaths(Path root) {

	/**
	 * 회의록 로고 파일 저장 기본 경로를 생성한다.
	 *
	 * <p>호출자/맥락: {@code MinutesServiceImpl.updateMinutesLogo}에서 putFile 경로로 사용한다.
	 *
	 * <p>부작용: 없음
	 *
	 * <p>반환값: {@code minutes/{minutesId}/logos} 형식의 상대 경로
	 *
	 * <p>아주 친절한 설명: 로고 파일은 minutes 단위로 묶어야 교체/정리가 단순해진다.
	 * 이 경로 규칙을 고정하면 운영 중 수동 파일 탐색 시에도 추적이 쉬워진다.
	 *
	 * @param minutesId 회의록 ID
	 * @return 로고 저장 상대 경로
	 */
	public String getMinutesLogoPath(Long minutesId) {
		return "minutes/" + minutesId + "/logos";
	}

	/**
	 * 세션 문서(PDF/DOCX/HWP) 저장 기본 경로를 생성한다.
	 *
	 * <p>호출자/맥락: {@code MinutesDocumentServiceImpl.persistGeneratedDocument}에서 putFile 경로로 사용한다.
	 *
	 * <p>부작용: 없음
	 *
	 * <p>반환값: {@code sessions/{sessionId}/minutes-documents} 형식의 상대 경로
	 *
	 * <p>아주 친절한 설명: 문서 생성은 세션 단위로 관리되므로 경로도 세션 기준으로 묶는다.
	 * 같은 세션에서 포맷만 다른 파일(PDF/DOCX/HWP)을 저장해도 같은 디렉터리 정책을 공유한다.
	 *
	 * @param sessionId 세션 ID
	 * @return 세션 문서 저장 상대 경로
	 */
	public String getMinutesDocumentPath(Long sessionId) {
		return "sessions/" + sessionId + "/minutes-documents";
	}

	/**
	 * 세션 녹음 backup stream 저장 기본 경로를 생성한다.
	 *
	 * <p>호출자/맥락: {@code StreamFileStorageServiceImpl}에서 녹음 청크를 누적 저장할 경로를 계산할 때 사용한다.
	 *
	 * <p>반환값: {@code sessions/{sessionId}/recording-backup} 형식의 상대 경로
	 *
	 * @param sessionId 세션 ID
	 * @return 세션 녹음 backup 저장 상대 경로
	 */
	public String getSessionStreamBackupPath(Long sessionId) {
		return "sessions/" + sessionId + "/recording-backup";
	}
}
