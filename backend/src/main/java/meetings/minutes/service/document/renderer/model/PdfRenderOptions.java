package meetings.minutes.service.document.renderer.model;

import lombok.Builder;
import lombok.Getter;

/**
 * PDF 렌더링 시 페이지 공통 영역(헤더/푸터) 옵션값을 전달하는 모델이다.
 *
 * <p>빈 값은 비활성으로 처리하며, 비영속 옵션으로만 사용한다.
 */
@Getter
@Builder
public class PdfRenderOptions {

    private final String headerText;
    private final String footerText;

    public static PdfRenderOptions empty() {
        return PdfRenderOptions.builder()
                .headerText(null)
                .footerText(null)
                .build();
    }
}
