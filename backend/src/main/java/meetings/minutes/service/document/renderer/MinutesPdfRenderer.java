package meetings.minutes.service.document.renderer;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.font.DocumentFontProvider;
import meetings.minutes.service.document.renderer.html.PdfHtmlTemplateBuilder;
import meetings.minutes.service.document.renderer.model.PdfRenderOptions;
import meetings.minutes.service.document.renderer.model.RenderedDocument;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.util.List;

/**
 * 페이지 모델을 PDF 바이트로 렌더링하는 컴포넌트다.
 *
 * <p>호출자/맥락: {@code MinutesDocumentServiceImpl.renderByFormat}에서 PDF 분기 시 호출한다.
 *
 * <p>책임:
 * <ul>
 *   <li>스냅샷+페이지 모델을 HTML 템플릿으로 변환한다.</li>
 *   <li>OpenHTMLtoPDF 엔진으로 A4 다페이지 PDF를 생성한다.</li>
 *   <li>파일명/MIME 타입이 포함된 {@link RenderedDocument}를 반환한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: snapshot/pages -> HTML 빌드 -> PDF 렌더 -> RenderedDocument
 *
 * <p>부작용: 없음 (메모리 내 렌더링만 수행)
 *
 * <p>아주 친절한 설명: PDF 생성은 템플릿 빌더와 렌더 엔진을 분리해 관리한다.
 * 이 클래스는 "렌더 실행"에 집중하고, 화면 구조 규칙은 HtmlTemplateBuilder에서 정의한다.
 */
@Component
@RequiredArgsConstructor
public class MinutesPdfRenderer {

    private final PdfHtmlTemplateBuilder htmlTemplateBuilder;
    private final DocumentFontProvider documentFontProvider;

    /**
     * 회의록 스냅샷과 페이지 모델을 PDF 문서로 렌더링한다.
     *
     * <p>호출자/맥락: 문서 생성 서비스의 PDF 생성 분기에서 사용한다.
     *
     * <p>데이터 흐름: 입력 모델 -> HTML 문자열 -> OpenHTMLtoPDF -> byte[] 결과
     *
     * <p>부작용: 없음
     *
     * <p>반환값: PDF 바이트/파일명/MIME 타입을 담은 렌더 결과
     *
     * <p>아주 친절한 설명: 로고 바이트가 없으면 템플릿 빌더가 로고 영역을 생략한다.
     * 렌더 실패 시 IllegalStateException으로 감싸 상위 서비스가 동일한 오류 계약으로 처리한다.
     *
     * @param snapshot 렌더링 메타/본문 스냅샷
     * @param pages 페이지네이션 완료 페이지 목록
     * @param logoBytes 로고 원본 바이트 (없으면 null 허용)
     * @param logoMimeType 로고 MIME 타입 (없으면 null 허용)
     * @return PDF 렌더 결과
     * @throws IllegalStateException PDF 렌더링 엔진 실행이 실패할 때
     */
    public RenderedDocument render(
            MinutesViewSnapshot snapshot,
            List<DocumentPageModel> pages,
            byte[] logoBytes,
            String logoMimeType,
            PdfRenderOptions options) {
        String html = htmlTemplateBuilder.build(snapshot, pages, logoBytes, logoMimeType, snapshot.getLogoPosition(), options);

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            documentFontProvider.registerFonts(builder);
            builder.withHtmlContent(html, null);
            builder.toStream(outputStream);
            builder.run();

            String fileName = "minutes-session-%d.pdf".formatted(snapshot.getSessionId());
            return RenderedDocument.builder()
                    .content(outputStream.toByteArray())
                    .fileName(fileName)
                    .mimeType(MinutesDocumentFormat.PDF.getMimeType())
                    .build();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to render PDF document", e);
        }
    }
}
