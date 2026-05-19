package meetings.minutes.service.document.renderer.font;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * PDF 렌더러에 한글 유니코드 폰트를 임베딩하는 공급자다.
 */
@Component
public class DocumentFontProvider {

    private static final String REGULAR_FONT_PATH = "fonts/NanumGothic.ttf";
    private static final String BOLD_FONT_PATH = "fonts/NanumGothicBold.ttf";

    private static final List<String> FONT_FAMILIES = List.of(
            "Malgun Gothic",
            "Noto Sans CJK KR"
    );

    /**
     * PDF 렌더러에 유니코드 한글 폰트를 임베딩 등록한다.
     *
     * @param builder PDF 렌더러 빌더
     */
    public void registerFonts(PdfRendererBuilder builder) {
        for (String family : FONT_FAMILIES) {
            registerFont(builder, REGULAR_FONT_PATH, family, 400);
            registerFont(builder, BOLD_FONT_PATH, family, 700);
        }
    }

    private void registerFont(PdfRendererBuilder builder, String fontPath, String family, Integer weight) {
        builder.useFont(
                () -> openFontStream(fontPath),
                family,
                weight,
                BaseRendererBuilder.FontStyle.NORMAL,
                true
        );
    }

    private InputStream openFontStream(String fontPath) {
        try {
            return new ClassPathResource(fontPath).getInputStream();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load font resource: " + fontPath, e);
        }
    }
}
