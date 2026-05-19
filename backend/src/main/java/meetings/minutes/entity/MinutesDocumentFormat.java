package meetings.minutes.entity;

import java.util.List;

/**
 * 회의록 문서 생성 서비스가 지원하는 출력 포맷 집합이다.
 *
 * <p>호출자/맥락: {@code MinutesDocumentServiceImpl}, 렌더러, DTO 계층에서 포맷 분기 기준으로 사용한다.
 *
 * <p>책임:
 * <ul>
 *   <li>파일 확장자 규약을 제공한다.</li>
 *   <li>HTTP/스토리지 연계에 필요한 MIME 타입을 제공한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: 요청 포맷 -> enum 선택 -> 확장자/콘텐츠 타입 결정 -> 파일 저장/응답
 *
 * <p>부작용: 없음
 *
 * <p>반환값: enum 상수 자체이며 반환값 없음
 *
 * <p>아주 친절한 설명: PDF, DOCX, HWP를 문자열 상수로 직접 비교하면 오타가 쉽게 난다.
 * 이 enum은 포맷 관련 규칙을 한곳으로 모아 서비스/렌더러/저장소가 같은 기준을 쓰게 만든다.
 */
public enum MinutesDocumentFormat {
    PDF("pdf", "application/pdf"),
    DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    HWP("hwp", "application/x-hwp"),
    TXT("txt", "text/plain;charset=UTF-8");

    private static final List<MinutesDocumentFormat> DOCUMENT_BUNDLE_FORMATS = List.of(PDF, DOCX, HWP);

    private final String extension;
    private final String mimeType;

    MinutesDocumentFormat(String extension, String mimeType) {
        this.extension = extension;
        this.mimeType = mimeType;
    }

    /**
     * 포맷에 대응하는 파일 확장자를 반환한다.
     *
     * <p>호출자/맥락: 파일명 생성, 스토리지 경로 결정, 응답 메타데이터 구성 시 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 소문자 확장자 문자열
     *
     * <p>아주 친절한 설명: 반환값에는 점(.)이 포함되지 않는다.
     * 예를 들어 PDF는 {@code pdf}, DOCX는 {@code docx}가 반환된다.
     *
     * @return 포맷에 매핑된 확장자 문자열
     */
    public String getExtension() {
        return extension;
    }

    /**
     * 포맷에 대응하는 MIME 타입을 반환한다.
     *
     * <p>호출자/맥락: 렌더 결과를 storage에 저장하거나 다운로드 응답 헤더를 구성할 때 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: RFC 기반 MIME 타입 문자열
     *
     * <p>아주 친절한 설명: MIME 타입이 정확해야 브라우저/문서 뷰어가 파일을 올바르게 해석한다.
     * 잘못된 값이면 문서가 다운로드되더라도 열기 방식이 깨질 수 있다.
     *
     * @return 포맷에 대응하는 MIME 타입
     */
    public String getMimeType() {
        return mimeType;
    }

    /**
     * 회의록 기본 문서 묶음에 포함되는 포맷을 고정 순서로 반환한다.
     *
     * @return PDF, DOCX, HWP 순서의 문서 묶음 포맷 목록
     */
    public static List<MinutesDocumentFormat> documentBundleFormats() {
        return DOCUMENT_BUNDLE_FORMATS;
    }
}
