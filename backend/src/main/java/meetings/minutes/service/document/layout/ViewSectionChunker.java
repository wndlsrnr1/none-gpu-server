package meetings.minutes.service.document.layout;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 장문 텍스트를 페이지네이션 친화 청크로 분할하는 도우미 컴포넌트다.
 *
 * <p>호출자/맥락: {@code ViewPaginationEngine}이 summary/meetingContent/custom 섹션 분할 시 호출한다.
 *
 * <p>책임:
 * <ul>
 *   <li>문단 경계(빈 줄 2개 이상)를 우선 보존한다.</li>
 *   <li>청크 최대 길이를 초과하는 문단은 강제 분할한다.</li>
 *   <li>빈 입력/null 입력을 안전하게 처리한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: 원본문자열 -> 문단 분해 -> 제한 길이 기준 청크 목록
 *
 * <p>부작용: 없음
 *
 * <p>아주 친절한 설명: 텍스트를 글자 수로만 자르면 문단 맥락이 깨져 읽기 어려워진다.
 * 이 컴포넌트는 먼저 문단 단위를 지키고, 정말 긴 문단만 예외적으로 쪼개도록 설계됐다.
 */
@Component
public class ViewSectionChunker {

    /**
     * 텍스트를 최대 길이 기준으로 여러 청크로 분할한다.
     *
     * <p>호출자/맥락: 페이지네이션 엔진이 장문 섹션 높이 계산/페이지 분배 전에 사용한다.
     *
     * <p>반환값: 순서를 보존한 청크 문자열 목록
     *
     * <p>아주 친절한 설명: null 또는 공백 입력은 "내용 없음"으로 간주해 빈 목록을 반환한다.
     * 반대로 내용이 있으면 최소 1개 이상 청크를 만들어 후속 단계가 null 체크 없이 처리할 수 있게 한다.
     *
     * @param text 분할할 원본 텍스트 (null 허용)
     * @param maxCharsPerChunk 청크 최대 문자 수 (1 이상 권장)
     * @return 분할 결과 청크 목록
     */
    public List<String> splitTextIntoChunks(String text, int maxCharsPerChunk) {
        String normalized = text == null ? "" : text.trim();
        if (normalized.isEmpty()) {
            return List.of();
        }

        String[] rawParagraphs = normalized.split("\\n{2,}");
        List<String> paragraphs = new ArrayList<>();
        for (String paragraph : rawParagraphs) {
            String trimmed = paragraph.trim();
            if (!trimmed.isEmpty()) {
                paragraphs.add(trimmed);
            }
        }
        if (paragraphs.isEmpty()) {
            paragraphs.add(normalized);
        }

        List<String> chunks = new ArrayList<>();
        String current = "";
        for (String paragraph : paragraphs) {
            if (paragraph.length() > maxCharsPerChunk) {
                if (!current.trim().isEmpty()) {
                    chunks.add(current.trim());
                    current = "";
                }
                chunks.addAll(splitLongParagraph(paragraph, maxCharsPerChunk));
                continue;
            }

            String candidate = current.isEmpty() ? paragraph : current + "\n\n" + paragraph;
            if (candidate.length() > maxCharsPerChunk) {
                if (!current.trim().isEmpty()) {
                    chunks.add(current.trim());
                }
                current = paragraph;
            } else {
                current = candidate;
            }
        }

        if (!current.trim().isEmpty()) {
            chunks.add(current.trim());
        }

        return chunks.isEmpty() ? List.of(normalized) : chunks;
    }

    /**
     * 단일 문단이 제한 길이를 초과할 때 고정 길이로 강제 분할한다.
     *
     * <p>호출자/맥락: {@link #splitTextIntoChunks(String, int)} 내부에서만 사용한다.
     *
     * <p>반환값: 공백 제거 후 비어있지 않은 조각 목록
     *
     * <p>아주 친절한 설명: 이 메서드는 마지막 안전망이다.
     * 문단 단위 유지가 불가능한 경우에만 사용되어 전체 분할 규칙의 예외 처리를 담당한다.
     *
     * @param paragraph 분할 대상 단일 문단
     * @param limit 분할 기준 길이
     * @return 강제 분할된 문단 조각 목록
     */
    private List<String> splitLongParagraph(String paragraph, int limit) {
        List<String> split = new ArrayList<>();
        int cursor = 0;
        while (cursor < paragraph.length()) {
            String piece = paragraph.substring(cursor, Math.min(paragraph.length(), cursor + limit)).trim();
            if (!piece.isEmpty()) {
                split.add(piece);
            }
            cursor += limit;
        }
        return split;
    }
}
