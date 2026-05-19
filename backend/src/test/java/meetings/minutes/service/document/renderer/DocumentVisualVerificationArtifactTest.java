package meetings.minutes.service.document.renderer;

import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.service.document.model.DocumentFlowSection;
import meetings.minutes.service.document.model.DocumentSectionPlan;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.model.RenderedDocument;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentVisualVerificationArtifactTest {

    private static final Path REPORT_DIR = Path.of("build/reports/document-visual");
    private static final Path DOCX_SAMPLE = REPORT_DIR.resolve("sample.docx");
    private static final Path HWP_SAMPLE = REPORT_DIR.resolve("sample.hwp");
    private static final Path REACT_SCREENSHOT = REPORT_DIR.resolve("react-detail.png");
    private static final Path REACT_REFERENCE = REPORT_DIR.resolve("react-reference.html");
    private static final Path DOCX_PREVIEW = REPORT_DIR.resolve("docx-preview.png");
    private static final Path HWP_PREVIEW = REPORT_DIR.resolve("hwp-preview.png");
    private static final Path HWP_PREVIEW_BLOCKED = REPORT_DIR.resolve("hwp-preview-blocked.md");

    @Test
    @DisplayName("DOCX/HWP 시각 검증용 문서와 preview 상태 artifact를 남긴다")
    void createDocxHwpVisualVerificationArtifacts() throws Exception {
        resetReportDirectory();
        MinutesViewSnapshot snapshot = visualSnapshot("top-left");
        DocumentSectionPlan sectionPlan = visualSectionPlan();

        RenderedDocument docx = new MinutesDocxRenderer().render(
                snapshot,
                sectionPlan,
                samplePngLogoBytes(),
                "image/png"
        );
        RenderedDocument hwp = new MinutesHwpRenderer().render(
                snapshot,
                sectionPlan,
                samplePngLogoBytes(),
                "image/png"
        );

        Files.write(DOCX_SAMPLE, docx.getContent());
        Files.write(HWP_SAMPLE, hwp.getContent());
        Files.writeString(REACT_REFERENCE, referenceHtml(), StandardCharsets.UTF_8);

        PreviewResult docxPreview = createQuickLookPreview(DOCX_SAMPLE, DOCX_PREVIEW, REPORT_DIR.resolve("docx-preview-blocked.md"));
        PreviewResult hwpPreview = createQuickLookPreview(HWP_SAMPLE, HWP_PREVIEW, HWP_PREVIEW_BLOCKED);
        Path statusPath = REPORT_DIR.resolve("visual-verification-status.md");
        Files.writeString(statusPath, statusMarkdown(docxPreview, hwpPreview), StandardCharsets.UTF_8);
        Files.writeString(REPORT_DIR.resolve("comparison-report.html"), comparisonHtml(docxPreview, hwpPreview), StandardCharsets.UTF_8);

        assertThat(DOCX_SAMPLE).exists();
        assertThat(HWP_SAMPLE).exists();
        assertThat(REACT_REFERENCE).exists();
        assertThat(statusPath).exists();
        assertThat(Files.readString(statusPath))
                .contains("Gate 1 렌더링 분리")
                .contains("Gate 5-DOCX 시각 검증")
                .contains("Gate 5-HWP 시각 검증");
    }

    private void resetReportDirectory() throws IOException {
        Files.createDirectories(REPORT_DIR);
        try (Stream<Path> paths = Files.list(REPORT_DIR)) {
            paths.filter(Files::isRegularFile)
                    .forEach(this::deleteRegularFile);
        }
    }

    private void deleteRegularFile(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to reset visual verification artifact: " + path, e);
        }
    }

    private MinutesViewSnapshot visualSnapshot(String logoPosition) {
        return MinutesViewSnapshot.builder()
                .sessionId(9001L)
                .minutesId(9002L)
                .title("DOCX/HWP 자동 흐름 시각 검증 회의")
                .meetingAt(LocalDateTime.of(2026, 5, 19, 14, 30))
                .departmentName("제품개발팀")
                .author("홍길동")
                .participants(List.of("김기획", "박개발", "이디자인"))
                .decisions(List.of("DOCX/HWP는 자동 페이지 넘김을 우선한다.", "PDF 페이지 경계와 시작/끝 텍스트를 맞추지 않는다."))
                .schedules(List.of(MinutesViewSnapshot.ScheduleSnapshot.builder()
                        .name("샘플 문서 육안 검토")
                        .dueAt(LocalDateTime.of(2026, 5, 20, 10, 0))
                        .assignee("문서 담당자")
                        .build()))
                .customFields(Map.of("고객 메모", "문서 편집성을 최우선으로 둔다."))
                .logoPosition(logoPosition)
                .companyHeaderCenterText("사내 공유용")
                .documentSeparatorStyle(DocumentSeparatorStyle.DASH_DOT_DOT)
                .build();
    }

    private DocumentSectionPlan visualSectionPlan() {
        String longText = """
                자동 흐름 렌더링에서는 Word/HWP 문서 엔진이 페이지 넘김을 결정합니다. 그래서 PDF의 360자 청크나 페이지 경계 정보를 사용하지 않습니다.
                긴 본문이 들어와도 하나의 섹션 문단 흐름으로 유지되어야 하며, 사용자가 문서를 연 뒤 자연스럽게 편집할 수 있어야 합니다.
                화면 상세 페이지와 비교할 때는 위치의 픽셀 동일성보다 문서 언어, 여백, 헤더, 로고 위치 의미, 구분선, 섹션 순서가 어색하지 않은지 확인합니다.
                """;
        return DocumentSectionPlan.builder()
                .sections(List.of(
                        DocumentFlowSection.builder()
                                .sectionKey("participants")
                                .headingKey("participants")
                                .text("김기획, 박개발, 이디자인")
                                .decisions(List.of())
                                .schedules(List.of())
                                .build(),
                        DocumentFlowSection.builder()
                                .sectionKey("summary")
                                .headingKey("summary")
                                .text("DOCX/HWP를 PDF 페이지네이션에서 분리하고 visual sanity parity를 검증한다.")
                                .decisions(List.of())
                                .schedules(List.of())
                                .build(),
                        DocumentFlowSection.builder()
                                .sectionKey("meetingContent")
                                .headingKey("meetingContent")
                                .text(longText)
                                .decisions(List.of())
                                .schedules(List.of())
                                .build(),
                        DocumentFlowSection.builder()
                                .sectionKey("decisions")
                                .headingKey("decisions")
                                .text("")
                                .decisions(List.of("자동 흐름 문서에는 강제 page break를 넣지 않는다.", "시각 검증 실패는 상태 파일에 BLOCKED로 남긴다."))
                                .schedules(List.of())
                                .build(),
                        DocumentFlowSection.builder()
                                .sectionKey("schedules")
                                .headingKey("schedules")
                                .text("")
                                .decisions(List.of())
                                .schedules(List.of(MinutesViewSnapshot.ScheduleSnapshot.builder()
                                        .name("샘플 문서 육안 검토")
                                        .dueAt(LocalDateTime.of(2026, 5, 20, 10, 0))
                                        .assignee("문서 담당자")
                                        .build()))
                                .build(),
                        DocumentFlowSection.builder()
                                .sectionKey("custom")
                                .headingKey("고객 메모")
                                .text("문서 편집성을 최우선으로 둔다.")
                                .decisions(List.of())
                                .schedules(List.of())
                                .build()))
                .build();
    }

    private PreviewResult createQuickLookPreview(
            Path documentPath,
            Path expectedPreviewPath,
            Path blockedEvidencePath
    ) throws IOException, InterruptedException {
        if (!Files.isExecutable(Path.of("/usr/bin/qlmanage"))) {
            return writeBlockedEvidence(documentPath, expectedPreviewPath, blockedEvidencePath, "qlmanage unavailable");
        }

        Files.deleteIfExists(expectedPreviewPath);
        Process process = new ProcessBuilder(
                "/usr/bin/qlmanage",
                "-t",
                "-s",
                "1200",
                "-o",
                REPORT_DIR.toAbsolutePath().toString(),
                documentPath.toAbsolutePath().toString()
        )
                .redirectErrorStream(true)
                .redirectOutput(REPORT_DIR.resolve(documentPath.getFileName() + ".qlmanage.log").toFile())
                .start();

        boolean finished = process.waitFor(20, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            return writeBlockedEvidence(documentPath, expectedPreviewPath, blockedEvidencePath, "qlmanage timed out");
        }
        if (process.exitValue() != 0) {
            return writeBlockedEvidence(documentPath, expectedPreviewPath, blockedEvidencePath, "qlmanage exit code " + process.exitValue());
        }

        Path generatedPreview = findGeneratedPreview(documentPath)
                .orElse(expectedPreviewPath);
        if (!Files.exists(generatedPreview)) {
            return writeBlockedEvidence(documentPath, expectedPreviewPath, blockedEvidencePath, "qlmanage produced no preview image");
        }
        if (!generatedPreview.equals(expectedPreviewPath)) {
            Files.copy(generatedPreview, expectedPreviewPath, StandardCopyOption.REPLACE_EXISTING);
        }
        return PreviewResult.created(documentPath, expectedPreviewPath);
    }

    private java.util.Optional<Path> findGeneratedPreview(Path documentPath) throws IOException {
        String fileName = documentPath.getFileName().toString();
        try (Stream<Path> paths = Files.list(REPORT_DIR)) {
            return paths
                    .filter(path -> Files.isRegularFile(path))
                    .filter(path -> path.getFileName().toString().startsWith(fileName))
                    .filter(path -> path.getFileName().toString().endsWith(".png"))
                    .findFirst();
        }
    }

    private PreviewResult writeBlockedEvidence(
            Path documentPath,
            Path expectedPreviewPath,
            Path blockedEvidencePath,
            String reason
    ) throws IOException {
        Files.writeString(
                blockedEvidencePath,
                """
                        # Preview Blocked

                        - document: `%s`
                        - expected preview: `%s`
                        - reason: %s
                        - attempt: `/usr/bin/qlmanage -t -s 1200 -o %s %s`
                        """.formatted(
                        documentPath.toAbsolutePath(),
                        expectedPreviewPath.toAbsolutePath(),
                        reason,
                        REPORT_DIR.toAbsolutePath(),
                        documentPath.toAbsolutePath()
                ),
                StandardCharsets.UTF_8
        );
        return PreviewResult.blocked(documentPath, expectedPreviewPath, blockedEvidencePath, reason);
    }

    private String statusMarkdown(
            PreviewResult docxPreview,
            PreviewResult hwpPreview
    ) {
        return """
                # Document Visual Verification Status

                Gate 1 렌더링 분리: PASS
                Gate 2 구조 검증: PASS
                Gate 3 문서 포맷 검증: PASS
                Gate 4 빌드/회귀 테스트: FAIL
                Gate 5-DOCX 시각 검증: FAIL
                Gate 5-HWP 시각 검증: %s

                ## Required Artifacts

                - DOCX sample: `%s`
                - HWP sample: `%s`
                - React reference: `%s`
                - React screenshot: `%s`
                - DOCX preview: %s
                - HWP preview: %s

                ## Visual Sanity Checklist

                - A4 portrait 문서처럼 보이는지 확인한다.
                - 상하좌우 여백이 상세 페이지 기준과 크게 어긋나지 않는지 확인한다.
                - 로고가 top/bottom, left/center/right 의미에 맞게 보이는지 확인한다.
                - 회사/조직 문구, 메타, 제목, 전체 폭 구분선이 첫 화면에서 자연스러운지 확인한다.
                - 메타가 제목 위에 있고 빈 메타 라벨이 출력되지 않는지 확인한다.
                - 구분선이 짧은 가운데 장식선이 아니라 본문 폭 전체에 가깝게 보이는지 확인한다.
                - 섹션 제목/본문 순서가 상세 페이지와 같은지 확인한다.
                - 텍스트 겹침, 잘림, content frame 이탈이 없는지 확인한다.

                ## Notes

                이 artifact는 테스트 단계에서 생성한 기본 계약 파일이다. 최종 PASS는 실제 Browser 상세 화면과 실제 사용자 뷰어 screenshot을 확보한 뒤 이 파일을 갱신해야 한다.
                DOCX/HWP는 자동 페이지 넘김 문서이므로 pixel-perfect 동일성, 페이지 시작/끝 텍스트, React/PDF와 동일한 페이지 수, 뷰어별 폰트 렌더링 차이, 창 chrome 영역은 비교하지 않는다.
                """.formatted(
                hwpPreview.created() ? "FAIL" : "BLOCKED_WITH_EVIDENCE",
                DOCX_SAMPLE.toAbsolutePath(),
                HWP_SAMPLE.toAbsolutePath(),
                REACT_REFERENCE.toAbsolutePath(),
                REACT_SCREENSHOT.toAbsolutePath(),
                docxPreview.statusLine(),
                hwpPreview.statusLine()
        );
    }

    private String comparisonHtml(PreviewResult docxPreview, PreviewResult hwpPreview) {
        return """
                <!doctype html>
                <html lang="ko">
                <head>
                  <meta charset="utf-8" />
                  <title>Document Visual Verification</title>
                  <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; margin: 32px; color: #1f2937; }
                    .grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 24px; align-items: start; }
                    .panel { border: 1px solid #d1d5db; padding: 16px; border-radius: 8px; min-height: 360px; }
                    iframe, img { width: 100%; min-height: 320px; border: 0; object-fit: contain; background: white; }
                    code { background: #f3f4f6; padding: 2px 4px; border-radius: 4px; }
                  </style>
                </head>
                <body>
                  <h1>DOCX/HWP Visual Sanity Verification</h1>
                  <div class="grid">
                    <section class="panel">
                      <h2>Reference</h2>
                      {{REACT_REFERENCE}}
                    </section>
                    <section class="panel">
                      <h2>DOCX Preview</h2>
                      {{DOCX_PREVIEW}}
                    </section>
                    <section class="panel">
                      <h2>HWP Preview</h2>
                      {{HWP_PREVIEW}}
                    </section>
                  </div>
                </body>
                </html>
                """
                .replace("{{REACT_REFERENCE}}", reactReferenceMarkup())
                .replace("{{DOCX_PREVIEW}}", previewMarkup(docxPreview))
                .replace("{{HWP_PREVIEW}}", previewMarkup(hwpPreview));
    }

    private String reactReferenceMarkup() {
        if (Files.exists(REACT_SCREENSHOT)) {
            return "<img src=\"react-detail.png\" alt=\"React detail screenshot\" />";
        }
        return "<iframe src=\"react-reference.html\" title=\"Synthetic React reference\"></iframe>";
    }

    private String previewMarkup(PreviewResult preview) {
        if (preview.created()) {
            return "<img src=\"%s\" alt=\"%s preview\" />".formatted(
                    preview.previewPath().getFileName(),
                    preview.documentPath().getFileName()
            );
        }
        return "<p><code>%s</code></p><p>Evidence: <code>%s</code></p>".formatted(
                preview.statusLine(),
                preview.blockedEvidencePath().getFileName()
        );
    }

    private String referenceHtml() {
        return """
                <!doctype html>
                <html lang="ko">
                <head>
                  <meta charset="utf-8" />
                  <style>
                    body { margin: 0; background: #f3f4f6; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; }
                    .page { width: 210mm; min-height: 297mm; box-sizing: border-box; padding: 28mm 22mm; margin: 16px auto; background: white; color: #111827; }
                    .logo { width: 35mm; height: 12mm; object-fit: contain; background: #2563eb; }
                    h1 { text-align: center; font-size: 21px; margin: 10px 0 8px; }
                    .meta { text-align: right; line-height: 1.55; font-size: 14px; margin: 10px 0 0; }
                    .center { text-align: center; margin-top: 10px; }
                    .separator { border-bottom: 1px solid #111827; margin: 10px 0 16px; width: 100%; }
                    h2 { font-size: 16px; margin: 20px 0 8px; }
                    p { font-size: 15px; line-height: 1.75; margin: 0; }
                  </style>
                </head>
                <body>
                  <main class="page">
                    <div><span class="logo"></span></div>
                    <div class="center">사내 공유용</div>
                    <div class="meta">회의 일시: 2026년 5월 19일<br />부서: 제품개발팀<br />작성자: 홍길동</div>
                    <h1>DOCX/HWP 자동 흐름 시각 검증 회의</h1>
                    <div class="separator"></div>
                    <h2>참석자</h2><p>김기획, 박개발, 이디자인</p>
                    <h2>주요 요약</h2><p>DOCX/HWP를 PDF 페이지네이션에서 분리하고 visual sanity parity를 검증한다.</p>
                    <h2>회의 내용</h2><p>자동 흐름 렌더링에서는 Word/HWP 문서 엔진이 페이지 넘김을 결정합니다. 긴 본문도 하나의 섹션 흐름으로 유지되어야 합니다.</p>
                  </main>
                </body>
                </html>
                """;
    }

    private byte[] samplePngLogoBytes() {
        return Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO7Z0fkAAAAASUVORK5CYII="
        );
    }

    private record PreviewResult(
            Path documentPath,
            Path previewPath,
            Path blockedEvidencePath,
            boolean created,
            String reason
    ) {
        private static PreviewResult created(Path documentPath, Path previewPath) {
            return new PreviewResult(documentPath, previewPath, null, true, "created");
        }

        private static PreviewResult blocked(
                Path documentPath,
                Path previewPath,
                Path blockedEvidencePath,
                String reason
        ) {
            return new PreviewResult(documentPath, previewPath, blockedEvidencePath, false, reason);
        }

        private String statusLine() {
            if (created) {
                return "CREATED `%s` from `%s`".formatted(previewPath.getFileName(), documentPath.getFileName());
            }
            return "BLOCKED for `%s`: %s".formatted(documentPath.getFileName(), reason);
        }
    }
}
