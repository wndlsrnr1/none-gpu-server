package meetings.minutes.service.document.renderer;

import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.service.document.layout.PdfPaginationEngine;
import meetings.minutes.service.document.layout.ViewSectionChunker;
import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.DocumentSectionModel;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.font.DocumentFontProvider;
import meetings.minutes.service.document.renderer.html.PdfHtmlTemplateBuilder;
import meetings.minutes.service.document.renderer.model.PdfRenderOptions;
import meetings.minutes.service.document.renderer.model.RenderedDocument;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MinutesPdfRendererTest {

    private final MinutesPdfRenderer renderer = new MinutesPdfRenderer(
            new PdfHtmlTemplateBuilder(),
            new DocumentFontProvider()
    );

    @Test
    @DisplayName("페이지 모델 기반으로 다페이지 PDF를 생성한다")
    void render_generatesMultipagePdfBinaryFromPageModel() throws Exception {
        String longBody = "장문 본문 ".repeat(1200);
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(33L)
                .minutesId(100L)
                .title("회의록 제목")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 10, 30))
                .departmentName("개발팀")
                .author("작성자")
                .participants(List.of("홍길동"))
                .decisions(List.of("결정 1"))
                .schedules(List.of())
                .customFields(Map.of())
                .logoPosition("top-left")
                .build();

        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(false)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("요약 내용")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(80)
                                        .build()))
                        .build(),
                DocumentPageModel.builder()
                        .pageIndex(1)
                        .firstPage(false)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("meetingContent-1")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text(longBody)
                                        .chunkIndex(1)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(80)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderer.render(snapshot, pages, null, null, PdfRenderOptions.empty());

        assertThat(rendered.getMimeType()).isEqualTo(MinutesDocumentFormat.PDF.getMimeType());
        assertThat(rendered.getFileName()).isEqualTo("minutes-session-33.pdf");
        assertThat(rendered.getContent()).isNotNull();
        assertThat(rendered.getContent().length).isGreaterThan(100);
        String pdfHeader = new String(rendered.getContent(), 0, 4, StandardCharsets.US_ASCII);
        assertThat(pdfHeader).isEqualTo("%PDF");

        try (PDDocument document = PDDocument.load(rendered.getContent())) {
            String extracted = new PDFTextStripper().getText(document);
            assertThat(document.getNumberOfPages()).isGreaterThan(1);
            assertThat(extracted).contains("요약");
            assertThat(extracted).contains("본문");
            assertThat(extracted).contains("작성자");
            assertThat(extracted).doesNotContain("#####");
            assertThat(extracted).doesNotContain("�");
        }
    }

    @Test
    @DisplayName("로고 좌중우 위치별 PDF를 생성할 수 있어야 한다")
    void render_generatesPdfForEveryLogoPosition() {
        List<String> logoPositions = List.of(
                "top-left",
                "top-center",
                "top-right",
                "bottom-left",
                "bottom-center",
                "bottom-right"
        );

        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("로고 위치 검증")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(40)
                                        .build()
                        ))
                        .build()
        );

        for (String logoPosition : logoPositions) {
            MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                    .sessionId(34L)
                    .minutesId(101L)
                    .title("로고 위치 PDF")
                    .meetingAt(LocalDateTime.of(2026, 2, 17, 10, 30))
                    .departmentName("개발팀")
                    .author("작성자")
                    .participants(List.of())
                    .decisions(List.of())
                    .schedules(List.of())
                    .customFields(Map.of())
                    .logoPosition(logoPosition)
                    .build();

            RenderedDocument rendered = renderer.render(
                    snapshot,
                    pages,
                    samplePngLogoBytes(),
                    "image/png",
                    PdfRenderOptions.empty()
            );

            String pdfHeader = new String(rendered.getContent(), 0, 4, StandardCharsets.US_ASCII);
            assertThat(pdfHeader).isEqualTo("%PDF");
        }
    }

    @Test
    @DisplayName("옵션 헤더/푸터는 페이지 공통 영역에 반복 렌더되고 자동 생성 문구는 없어야 한다")
    void render_rendersOptionalHeaderFooterWithoutAutoGeneratedText() throws Exception {
        String longBody = "중간 길이 본문 ".repeat(450);
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(44L)
                .minutesId(200L)
                .title("페이지 공통영역 검증")
                .meetingAt(LocalDateTime.of(2026, 2, 20, 13, 0))
                .departmentName("개발팀")
                .author("작성자")
                .participants(List.of("홍길동"))
                .decisions(List.of("결정 1"))
                .schedules(List.of())
                .customFields(Map.of())
                .logoPosition("top-left")
                .build();

        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(false)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("요약")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(40)
                                        .build(),
                                DocumentSectionModel.builder()
                                        .id("meetingContent-0")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text(longBody)
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(180)
                                        .build()
                        ))
                        .build(),
                DocumentPageModel.builder()
                        .pageIndex(1)
                        .firstPage(false)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("meetingContent-1")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text("다음 페이지 본문")
                                        .chunkIndex(1)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(90)
                                        .build()
                        ))
                        .build()
        );

        RenderedDocument rendered = renderer.render(
                snapshot,
                pages,
                null,
                null,
                PdfRenderOptions.builder()
                        .headerText("사내 배포용")
                        .footerText("CONFIDENTIAL")
                        .build()
        );
        try (PDDocument document = PDDocument.load(rendered.getContent())) {
            assertThat(document.getNumberOfPages()).isGreaterThanOrEqualTo(2);
            String extracted = new PDFTextStripper().getText(document);
            assertThat(extracted).contains("요약");
            assertThat(extracted).doesNotContain("자동 생성");
            assertThat(extracted).doesNotContain("Meeting Flow");
        }
    }

    @Test
    @DisplayName("연속 청크가 페이지를 넘어가도 헤더는 1회만 보이고 '(계속)' 문구는 없어야 한다")
    void render_rendersSingleHeadingAcrossPageBoundaryWithoutContinuationLabel() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(45L)
                .minutesId(201L)
                .title("연속 청크 헤더 검증")
                .meetingAt(LocalDateTime.of(2026, 2, 20, 15, 0))
                .departmentName("QA팀")
                .author("검증자")
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .customFields(Map.of())
                .logoPosition("top-left")
                .build();

        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(false)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("meetingContent-0")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text("첫 번째 청크 본문")
                                        .chunkIndex(0)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(120)
                                        .build()
                        ))
                        .build(),
                DocumentPageModel.builder()
                        .pageIndex(1)
                        .firstPage(false)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("meetingContent-1")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text("두 번째 청크 본문")
                                        .chunkIndex(1)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(110)
                                        .build()
                        ))
                        .build()
        );

        RenderedDocument rendered = renderer.render(snapshot, pages, null, null, PdfRenderOptions.empty());

        try (PDDocument document = PDDocument.load(rendered.getContent())) {
            String extracted = new PDFTextStripper().getText(document);

            assertThat(document.getNumberOfPages()).isGreaterThanOrEqualTo(2);
            assertThat(extracted).doesNotContain("(계속)");
        }
    }

    @Test
    @DisplayName("meetingOverview 렌더링은 snapshot 원문이 아닌 section chunk text를 사용해야 한다")
    void render_usesMeetingOverviewChunkTextInsteadOfSnapshotRawText() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(46L)
                .minutesId(202L)
                .title("회의 개요 청크 계약")
                .meetingAt(LocalDateTime.of(2026, 2, 20, 15, 30))
                .departmentName("QA팀")
                .author("검증자")
                .meetingOverview("스냅샷 원문 전용 텍스트")
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .customFields(Map.of())
                .logoPosition("top-left")
                .build();

        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("meetingOverview-0")
                                        .sectionKey("meetingOverview")
                                        .headingKey("meetingOverview")
                                        .text("페이지 청크 텍스트")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(50)
                                        .build()
                        ))
                        .build()
        );

        RenderedDocument rendered = renderer.render(snapshot, pages, null, null, PdfRenderOptions.empty());

        try (PDDocument document = PDDocument.load(rendered.getContent())) {
            String extracted = new PDFTextStripper().getText(document);
            assertThat(extracted).contains("페이지");
            assertThat(extracted).contains("청크");
            assertThat(extracted).contains("텍스트");
            assertThat(extracted).doesNotContain("스냅샷 원문 전용 텍스트");
        }
    }

    @Test
    @DisplayName("현재 상세 페이지 8번 기준 PDF는 웹과 같은 3페이지로 렌더링되어야 한다")
    void render_detailEightLikeSnapshotKeepsWebPageCount() throws Exception {
        MinutesViewSnapshot snapshot = detailEightLikeSnapshot();
        List<DocumentPageModel> pages = new PdfPaginationEngine(new ViewSectionChunker()).paginate(snapshot);

        assertThat(pages)
                .withFailMessage(() -> "PDF page model differs from web detail page:\n" + pageSignature(pages))
                .hasSize(3);

        RenderedDocument rendered = renderer.render(
                snapshot,
                pages,
                null,
                null,
                PdfRenderOptions.empty()
        );

        try (PDDocument document = PDDocument.load(rendered.getContent())) {
            assertThat(document.getNumberOfPages()).isEqualTo(3);
        }
    }

    private MinutesViewSnapshot detailEightLikeSnapshot() {
        return MinutesViewSnapshot.builder()
                .sessionId(4L)
                .minutesId(8L)
                .title("AI 기반 다채널 콘텐츠 자동 생성 시스템(초안 기반) 구축 논의")
                .meetingAt(LocalDateTime.of(2026, 4, 24, 4, 17, 9))
                .departmentName(null)
                .author("User")
                .participants(List.of("화자 1", "화자 2", "Unknown"))
                .summary("""
                        1. 블로그, 인스타, 영상 등 다양한 채널의 콘텐츠 생성을 위해 공통 기반이 되는 '초안(Draft)' 중심의 시스템을 구축하기로 합의했다.
                        2. AI 이미지 생성 시 발생하는 텍스트 맞춤법 및 수정 불가 문제를 해결하기 위해, 이미지 생성과 텍스트 덧입히기 작업을 분리하여 처리하기로 결정했다.
                        3. SEO 상위 노출을 위한 키워드 추출 기능을 반영하고, 향후 고객 문의 대응을 위해 AI 프롬프트 및 결과물 로그 데이터를 삭제 없이 저장하기로 합의했다.
                        """)
                .meetingContent(detailEightMeetingContent())
                .decisions(List.of(
                        "블로그, 영상 등 다채널 확장이 용이한 '마스터 초안(시놉시스)' 기반의 콘텐츠 생성 아키텍처 도입",
                        "AI 이미지 생성 과정에서 텍스트 생성은 배제하고, 생성된 이미지 위에 별도로 텍스트를 입히는 이원화 방식 적용",
                        "콘텐츠 상위 노출(SEO)을 위한 제목/본문 키워드 추출 기능 구현 및 DB 연동",
                        "고객 문의(CS) 대응 및 원인 분석을 위해 AI 생성 로그(프롬프트 및 결과 데이터)의 영구 저장 정책 도입"
                ))
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("AI 스토리 레퍼런스 자료 공유")
                                .speaker("화자 2")
                                .assignee("화자 2")
                                .build()
                ))
                .sectionOrders(List.of("참석자", "주요요약", "결정사항", "향후일정", "회의내용", "기타"))
                .customFields(Map.of("기타", "기타쳤음"))
                .logoPosition("bottom-left")
                .companyHeaderCenterText("아이디어 콘서트 / 가나다")
                .documentSeparatorStyle(DocumentSeparatorStyle.DASHED)
                .build();
    }

    private String detailEightMeetingContent() {
        String contentUnit = """
                1. 콘텐츠 다채널 자동 생성을 위한 초안 시스템 기획

                    - 논의 흐름: 화자 2는 블로그, 인스타, 스레드, 영상 등 다양한 플랫폼에 올릴 콘텐츠를 매번 개별적으로 작업하는 것이 비효율적이라고 지적함. 이를 해결하기 위해 하나의 공통 '초안(시놉시스)'을 먼저 만들고, 이 초안을 바탕으로 각 채널 성격에 맞는 텍스트와 이미지를 파생시키는 방식을 제안함.

                    - 의사결정 배경: 각 채널별로 별도 스토리를 기획하면 작업 시간이 길어지고 콘텐츠의 일관성이 떨어지므로, 핵심 정보를 담은 마스터 초안을 통해 생성 효율성을 극대화하기 위함.

                    - 실행 과제: 화자 2가 기존에 만들어본 'AI 스토리' 시스템 구조 및 관련 레퍼런스 자료(플로킷 등)를 공유하기로 함.

                    - 보류 이슈: 초안을 시스템적으로 어떻게 구조화하고(JSON 등), 각 플랫폼 플랫폼의 특성에 맞는 프롬프트를 어떻게 세분화하여 시스템에 녹여낼지에 대한 구체적인 로직 설계 방안.

                2. AI 이미지 및 텍스트 생성 방식 최적화

                    - 논의 흐름: AI가 이미지를 생성할 때 이미지 내에 텍스트를 직접 넣게 하면 맞춤법 오류가 빈번하게 발생하고, 생성 후 수정이 불가능하다는 기술적 한계가 논의됨. 이에 화자 2는 AI 이미지 생성 모델은 순수 이미지만 그리게 하고, 텍스트는 별도의 기능(에디터 등)으로 덧입히는 분리 방식을 강력히 권장함.

                    - 의사결정 배경: AI 생성 텍스트의 부정확성으로 인한 콘텐츠 품질 저하를 막고, 사용자(혹은 관리자)가 오탈자를 유연하게 수정할 수 있는 환경을 제공하여 실무 활용도를 높이기 위함.

                    - 실행 과제: 시스템 설계 시 이미지 생성 모듈과 텍스트 오버레이(입력) 기능을 완전히 분리하여 기획함.

                    - 보류 이슈: 생성된 이미지 위에 텍스트를 입히는 구체적인 기술적 구현 방법(라이브러리 적용 등)과 에디터 연동 시의 세부 UI/UX 기획 사항.

                3. SEO 키워드 추출 및 데이터 로깅 정책

                    - 논의 흐름: 블로그 등 상위 노출(SEO)을 목적으로 제목과 본문에서 키워드를 추출하여 활용하는 기능이 논의됨. 키워드 관리를 위해 DB나 엑셀 저장이 필요하다는 의견이 제시됨. 추가로, 시스템 백엔드 로직상 사용자가 AI를 이용해 생성한 프롬프트와 결과물 데이터가 일정 기간 후 삭제될 위험성이 제기됨. 화자 2는 추후 CS 대응 및 트러블슈팅을 위해 모든 로그를 무조건 저장해야 한다고 강조함.

                    - 의사결정 배경: 상위 노출 지원은 콘텐츠 마케팅 툴의 핵심 기능이므로 키워드 추출 및 관리 기능이 필수적임. 또한, AI 모델의 예기치 않은 결과물 생성이나 고객 클레임 발생 시 정확한 원인을 파악하기 위해 과거 생성 이력 보존이 반드시 필요함.

                    - 실행 과제: 개발팀은 키워드 추출 및 DB 저장 로직을 시스템에 반영하고, AI 프롬프트 및 결과물 로그가 주기적으로 삭제되지 않도록 백엔드 데이터베이스 저장 정책을 전면 수정함.

                    - 보류 이슈: 대량의 텍스트 로그 데이터를 장기간 무제한 저장할 경우 발생할 수 있는 서버 스토리지 비용 및 DB 부하 문제에 대한 모니터링 및 아카이빙 정책 수립 방안.
                """.stripTrailing();
        return contentUnit + "\n" + contentUnit;
    }

    private String pageSignature(List<DocumentPageModel> pages) {
        StringBuilder signature = new StringBuilder();
        for (DocumentPageModel page : pages) {
            signature.append("page ")
                    .append(page.getPageIndex() + 1)
                    .append(": ");
            for (DocumentSectionModel section : page.getSections()) {
                signature.append(section.getSectionKey())
                        .append('[')
                        .append(section.getId())
                        .append(':')
                        .append(section.getEstimatedHeightMm())
                        .append("mm] ");
            }
            signature.append('\n');
        }
        return signature.toString();
    }

    private byte[] samplePngLogoBytes() {
        return Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO7Z0fkAAAAASUVORK5CYII="
        );
    }
}
