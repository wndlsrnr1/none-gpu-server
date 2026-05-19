package meetings.minutes.service.document.renderer.font;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentFontProviderTest {

    @Test
    @DisplayName("한글 폰트를 임베딩하면 PDF 추출 텍스트에 한글이 보존된다")
    void registerFonts_embedsUnicodeCapableFont_forKoreanText() throws Exception {
        DocumentFontProvider fontProvider = new DocumentFontProvider();
        PdfRendererBuilder builder = new PdfRendererBuilder();

        fontProvider.registerFonts(builder);

        String html = """
                <!DOCTYPE html>
                <html lang="ko">
                <head>
                  <meta charset="UTF-8" />
                  <style>
                    * { font-family: 'Malgun Gothic', sans-serif; }
                  </style>
                </head>
                <body>
                  한글 테스트
                </body>
                </html>
                """;

        byte[] pdfBytes;
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(outputStream);
            builder.run();
            pdfBytes = outputStream.toByteArray();
        }

        assertThat(new String(pdfBytes, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        try (PDDocument document = PDDocument.load(pdfBytes)) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("한글");
            assertThat(text).contains("테스트");
            assertThat(text).doesNotContain("#####");
        }
    }
}
