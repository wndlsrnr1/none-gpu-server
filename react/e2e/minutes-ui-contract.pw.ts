import { test, expect, Page, Route } from "@playwright/test";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

const readSource = (relativePath: string): string =>
  readFileSync(join(reactRoot, relativePath), "utf8");

async function seedAuth(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "test-access-token");
    localStorage.setItem("refreshToken", "test-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "9",
        name: "모바일 계약 테스터",
        email: "minutes-ui@test.dev",
      }),
    );
  });
}

async function mockRecordsApi(
  page: Page,
  documentDownloadRequests: string[] = [],
  transcriptSourceDownloadRequests: string[] = [],
  minutesListRequests: number[] = [],
): Promise<void> {
  let documentSizeBytes = 1536;
  const templateBody = {
    id: 14,
    companyId: 1,
    departmentId: 1,
    departmentName: "QA",
    name: "모바일 계약 템플릿",
    description: "모바일 CTA 계약 검증용 템플릿",
    logPosition: "TOP_LEFT",
    emailRecipients: ["minutes-ui@test.dev"],
    orders: ["참석자", "주요요약", "결정사항", "향후일정", "회의내용", "비고"],
    logoFileUrl: null,
    isDefault: false,
    useMeetingOverview: false,
    useMeetingContent: true,
    useAuthor: true,
    useParticipants: true,
    useTitle: true,
    useSummary: true,
    useDecisions: true,
    useFutureSchedule: true,
    useRemarks: true,
    useMeetingDate: true,
    fieldsSchemaJson: [],
    createdAt: "2026-03-05T10:00:00.000Z",
    updatedAt: "2026-03-05T10:00:00.000Z",
  };

  await page.route("**/api/v1/**", async (route: Route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;

    if (path.endsWith("/users/me/profile")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 9,
            username: "모바일 계약 테스터",
            email: "minutes-ui@test.dev",
            phoneNumber: "010-1111-2222",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/wallet")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 1,
            companyId: 1,
            creditBalance: 1000,
            storageBytes: 123456,
            storageExpiresAt: "2027-01-01T00:00:00.000Z",
            createdAt: "2026-01-01T00:00:00.000Z",
            updatedAt: "2026-01-01T00:00:00.000Z",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes")) {
      const keyword = url.searchParams.get("keyword") ?? "";
      minutesListRequests.push(documentSizeBytes);

      if (keyword === "내용") {
        await route.fulfill({
          status: 200,
          contentType: "application/json",
          body: JSON.stringify({
            errorCode: null,
            errorMessage: null,
            body: {
              count: 0,
              results: [],
            },
          }),
        });
        return;
      }

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: 1,
            results: [
              {
                id: "minutes-ui-1",
                sessionId: "minutes-ui-session-1",
                title: "주인국 업무 마무리 일정 보고",
                meetingAt: "2026-03-04T09:00:00",
                durationSec: 300,
                summary: "모바일 UI 계약 검증용 요약",
                templateName: "기본 템플릿",
                author: "홍길동",
                departmentName: "QA",
                createdAt: "2026-03-05T10:00:00.000Z",
                updatedAt: "2026-03-05T10:00:00.000Z",
                logoFileUrl: null,
                logoPosition: "top-left",
                emailRecipients: [],
                documentSizeBytes,
              },
            ],
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes/minutes-ui-1")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: "minutes-ui-1",
            sessionId: "minutes-ui-session-1",
            title: "주인국 업무 마무리 일정 보고",
            meetingAt: "2026-03-04T09:00:00",
            summary: "모바일 UI 계약 검증용 요약",
            meetingOverview: "개요",
            meetingContent: "본문",
            remarks: "비고",
            participants: ["홍길동"],
            decisions: ["결정사항"],
            schedules: [],
            templateId: 701,
            templateName: "기본 템플릿",
            departmentName: "QA",
            author: "홍길동",
            sectionOrders: ["summary"],
            customFields: {},
            logoPosition: "top-left",
            emailRecipients: [],
            createdById: 9,
            createdAt: "2026-03-05T10:00:00.000Z",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes/minutes-ui-1/documents/email")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            requestedRecipients: ["recipient@example.com"],
            sentRecipients: ["recipient@example.com"],
            failedRecipients: [],
            requestedCount: 1,
            sentCount: 1,
            failedCount: 0,
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes/minutes-ui-1/documents")) {
      documentDownloadRequests.push(url.searchParams.get("format") ?? "");
      documentSizeBytes = 2048;
      await route.fulfill({
        status: 200,
        contentType: "application/x-hwp",
        headers: {
          "content-disposition": 'attachment; filename="minutes-ui-1.hwp"',
        },
        body: "hwp-bytes",
      });
      return;
    }

    if (path.endsWith("/minutes/minutes-ui-1/transcript-source")) {
      transcriptSourceDownloadRequests.push("minutes-ui-1");
      documentSizeBytes = 3072;
      await route.fulfill({
        status: 200,
        contentType: "text/plain;charset=UTF-8",
        headers: {
          "content-disposition": 'attachment; filename="minutes-ui-1-transcript.txt"',
        },
        body: "SPEAKER_00: 회의를 시작합니다.",
      });
      return;
    }

    if (path.endsWith("/sessions/minutes-ui-session-1/audio/download")) {
      await route.fulfill({
        status: 200,
        contentType: "audio/webm",
        headers: {
          "content-disposition": 'attachment; filename="recording-minutes-ui-session-1.webm"',
        },
        body: "audio-bytes",
      });
      return;
    }

    if (path.endsWith("/templates/14")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: templateBody,
        }),
      });
      return;
    }

    if (path.endsWith("/templates")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: 1,
            next: null,
            previous: null,
            results: [templateBody],
          },
        }),
      });
      return;
    }

    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({ errorCode: null, errorMessage: null, body: {} }),
    });
  });
}

interface MinutesListRequestLog {
  page: string | null;
  size: string | null;
  keyword: string | null;
  categoryId: string | null;
}

async function mockPaginatedRecordsApi(
  page: Page,
  requests: MinutesListRequestLog[],
): Promise<void> {
  await page.route("**/api/v1/**", async (route: Route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;

    if (path.endsWith("/users/me/profile")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 9,
            username: "페이지네이션 테스터",
            email: "records-pagination@test.dev",
            phoneNumber: "010-1111-2222",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/wallet")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 1,
            companyId: 1,
            creditBalance: 1000,
            storageBytes: 123456,
            storageExpiresAt: "2027-01-01T00:00:00.000Z",
            createdAt: "2026-01-01T00:00:00.000Z",
            updatedAt: "2026-01-01T00:00:00.000Z",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/template-categories")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: 2,
            next: null,
            previous: null,
            results: [
              {
                id: 101,
                companyId: 1,
                name: "기획",
                createdAt: "2026-03-01T00:00:00.000Z",
                updatedAt: "2026-03-01T00:00:00.000Z",
              },
              {
                id: 102,
                companyId: 1,
                name: "리뷰",
                createdAt: "2026-03-01T00:00:00.000Z",
                updatedAt: "2026-03-01T00:00:00.000Z",
              },
            ],
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes")) {
      const requestedPage = Number(url.searchParams.get("page") ?? "0");
      const requestedSize = Number(url.searchParams.get("size") ?? "5");
      const keyword = url.searchParams.get("keyword") ?? "";
      const startIndex = requestedPage * requestedSize;
      const totalMinutes = keyword === "검색어" ? 0 : 26;

      requests.push({
        page: url.searchParams.get("page"),
        size: url.searchParams.get("size"),
        keyword,
        categoryId: url.searchParams.get("categoryId"),
      });

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: totalMinutes,
            next: startIndex + requestedSize < totalMinutes
              ? `/api/v1/minutes?page=${requestedPage + 1}`
              : null,
            previous: requestedPage > 0 ? `/api/v1/minutes?page=${requestedPage - 1}` : null,
            results: Array.from({ length: Math.max(0, Math.min(requestedSize, totalMinutes - startIndex)) }).map(
              (_, index) => {
                const itemNumber = startIndex + index + 1;
                return {
                  id: `records-page-${itemNumber}`,
                  sessionId: `records-session-${itemNumber}`,
                  title: `회의 기록 ${itemNumber}`,
                  meetingAt: "2026-03-04T09:00:00",
                  durationSec: 180 + itemNumber,
                  summary: "페이지네이션 계약 검증용 요약",
                  templateName: "기본 템플릿",
                  author: "홍길동",
                  departmentName: "QA",
                  createdAt: "2026-03-05T10:00:00.000Z",
                  updatedAt: "2026-03-05T10:00:00.000Z",
                  logoFileUrl: null,
                  logoPosition: "top-left",
                  emailRecipients: [],
                };
              },
            ),
          },
        }),
      });
      return;
    }

    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({ errorCode: null, errorMessage: null, body: {} }),
    });
  });
}

async function expectFullBleedHeader(page: Page): Promise<void> {
  const header = page.locator("header").first();
  await expect(header).toBeVisible();
  const headerBox = await header.boundingBox();

  expect(headerBox).not.toBeNull();

  if (!headerBox) {
    throw new Error("missing header box");
  }

  expect(headerBox.x).toBeLessThanOrEqual(1);
  expect(Math.abs(headerBox.width - page.viewportSize()!.width)).toBeLessThanOrEqual(1);
}

async function expectCenteredContent(
  page: Page,
  testId: string,
  maxWidth: number,
): Promise<void> {
  const box = await page.getByTestId(testId).boundingBox();
  const viewportWidth = page.viewportSize()!.width;

  expect(box).not.toBeNull();

  if (!box) {
    throw new Error(`missing ${testId} box`);
  }

  expect(box.width).toBeLessThanOrEqual(maxWidth);
  expect(box.width).toBeLessThanOrEqual(viewportWidth);
  expect(Math.abs(box.x - (viewportWidth - box.width) / 2)).toBeLessThanOrEqual(2);
}

test("@minutes-copy main/templates copy contract", async () => {
  const mainPage = readSource("pages/main/index.tsx");
  const bottomNavigation = readSource(
    "components/navigation/BottomNavigation.tsx",
  );
  const templateList = readSource(
    "pages/templates/components/TemplateList.tsx",
  );

  expect(mainPage).toContain("회의(미팅·보고서) 양식만들기");
  expect(bottomNavigation).toContain("공지/요청");
  expect(bottomNavigation).toContain("회의 기록");
  expect(templateList).toContain("회의(보고) 양식");
  expect(templateList).toContain(
    "우리만의 문서스타일로 만들 수 있는 기능입니다",
  );
});

test("@minutes-records-filename uses title10 + meeting datetime format", async () => {
  const recordsPage = readSource("pages/records/MeetingRecordsPage.tsx");
  const actionsHook = readSource("hooks/useMinutesDocumentActions.ts");
  const filenameUtil = readSource("utils/minutesDocumentFilename.ts");

  expect(recordsPage).toContain("useMinutesDocumentActions");
  expect(actionsHook).toContain("buildMinutesDocumentFilename");
  expect(filenameUtil).toContain("slice(0, 10)");
  expect(filenameUtil).toContain("YYMMDDHHmm");
});

test("@minutes-records-compact-table storage column source contract", async () => {
  const audioRecordsPage = readSource("pages/records/AudioRecordsPage.tsx");
  const documentRecordsPage = readSource("pages/records/DocumentRecordsPage.tsx");
  const compactTable = readSource("pages/records/components/RecordsCompactTable.tsx");
  const minutesActionsHook = readSource("hooks/useMinutesDocumentActions.ts");

  expect(compactTable).toContain("columns: RecordsCompactTableColumn[]");
  expect(compactTable).toContain('data-testid="records-compact-scroll"');
  expect(compactTable).toContain("min-w-[35rem]");
  expect(compactTable).toContain('role="button"');
  expect(compactTable).toContain("onKeyDown");
  expect(compactTable).toContain("event.key !== 'Enter' && event.key !== ' '");
  expect(compactTable).not.toContain("handleRowKeyDown");

  expect(audioRecordsPage).toContain("header: '길이'");
  expect(audioRecordsPage).toContain("key: 'audio-download'");
  expect(audioRecordsPage).toContain("/assets/records/download-01.svg");
  expect(audioRecordsPage).toContain("handleDownloadAudio(meeting.sessionId)");
  expect(audioRecordsPage).toContain("event.stopPropagation()");
  expect(audioRecordsPage).not.toContain("음성파일");

  const meetingsApi = readSource("api/modules/meetings.ts");
  const recordsLogic = readSource("hooks/useRecordsLogic.ts");
  expect(meetingsApi).toContain("/sessions/${sessionId}/audio/download");
  expect(meetingsApi).toContain("responseType: 'blob'");
  expect(recordsLogic).toContain("triggerBlobDownload");
  expect(recordsLogic).toContain("같은 회사의 회의 녹음만 다운로드할 수 있습니다.");

  expect(documentRecordsPage).toContain("header: '다운로드'");
  expect(documentRecordsPage).toContain("header: '회의전사 원본'");
  expect(documentRecordsPage).toContain("header: '용량'");
  expect(documentRecordsPage).toContain("documentSizeBytes");
  expect(documentRecordsPage).not.toContain("0.3 MB");
  expect(documentRecordsPage).toContain("key: 'transcript-source'");
  expect(documentRecordsPage).toContain("/assets/records/download-01.svg");
  expect(documentRecordsPage).toContain("DownloadModal");
  expect(documentRecordsPage).toContain("useMinutesDocumentActions");
  expect(documentRecordsPage).toContain("downloadTranscriptSource(meeting)");
  expect(documentRecordsPage).toContain("event.stopPropagation()");
  expect(documentRecordsPage).not.toContain("api/modules/meetings");
  expect(documentRecordsPage).not.toContain("triggerBlobDownload");
  expect(minutesActionsHook).toContain("$axios.meetings.downloadMinutesTranscriptSource");
  expect(minutesActionsHook).toContain("$axios.meetings.downloadMinutesDocument");
  expect(meetingsApi).toContain("/minutes/${id}/transcript-source");
});

test("@minutes-detail-actions detail has records-parity actions", async () => {
  const detailPage = readSource("pages/meeting/detail/index.tsx");

  expect(detailPage).toContain("다운로드");
  expect(detailPage).toContain("이메일");
  expect(detailPage).toContain("삭제하기");
  expect(detailPage).toContain("useMinutesDocumentActions");
});

test("@minutes-mobile-layout source contract for detail header and records card actions", async () => {
  const detailPage = readSource("pages/meeting/detail/index.tsx");
  const previewPage = readSource("pages/meeting/PreviewPage.tsx");
  const generatingPage = readSource("pages/meeting/GeneratingPage.tsx");
  const templateSelectionPage = readSource("pages/meeting/TemplateSelectionPage.tsx");
  const appPageLayout = readSource("components/layout/AppPageLayout.tsx");
  const indexCss = readSource("index.css");
  const mainLayout = readSource("layout/MainLayout.tsx");
  const bottomNavigationHiddenRoutes = readSource(
    "components/navigation/bottomNavigationHiddenRoutes.json",
  );
  const recordsPage = readSource("pages/records/MeetingRecordsPage.tsx");
  const meetingCard = readSource("pages/records/components/MeetingCard.tsx");
  const minutesDeleteModal = readSource("components/modals/MinutesDeleteModal.tsx");
  const downloadModal = readSource("components/modals/DownloadModal.tsx");
  const minutesEmailModal = readSource("components/modals/MinutesEmailModal.tsx");
  const minutesActionsHook = readSource("hooks/useMinutesDocumentActions.ts");

  expect(detailPage).not.toContain("DocumentViewLayout");
  expect(detailPage).not.toContain("max-w-[22.5rem]");
  expect(detailPage).toContain("AppPageHeader");
  expect(detailPage).toContain("AppPageContent");
  expect(detailPage).not.toContain("max-w-[var(--app-header-inner-max)]");
  expect(detailPage).not.toContain("max-w-[var(--app-document-max)]");
  expect(detailPage).toContain('data-testid="meeting-detail-content"');
  expect(detailPage).toContain('data-testid="meeting-detail-summary-inner"');
  expect(appPageLayout).toContain("h-[3.5rem]");
  expect(appPageLayout).toContain("max-w-[var(--app-content-max)]");
  expect(appPageLayout).toContain("px-[var(--app-page-padding)]");
  expect(detailPage).toContain("h-[8.4375rem]");
  expect(detailPage).toContain("h-[2.125rem]");
  expect(detailPage).toContain("bg-[#F8FAFC]");
  expect(detailPage).toContain("#EEF2F6");
  expect(detailPage).toContain("#E3E8EF");
  expect(detailPage).toContain("#2B7FFF");
  expect(detailPage).toContain("/assets/detail/calendar-dots.svg");
  expect(detailPage).toContain("/assets/detail/user.svg");
  expect(detailPage).toContain("/assets/detail/pencil-line.svg");
  expect(detailPage).toContain("/assets/detail/download-01.svg");
  expect(detailPage).toContain("/assets/detail/mail-02.svg");
  expect(detailPage).toContain("/assets/detail/trash-01.svg");
  expect(detailPage).toContain("/assets/detail/dots-vertical.svg");
  expect(detailPage).toContain('aria-label="회의록 수정"');
  expect(detailPage).toContain('aria-label="회의록 저장"');
  expect(detailPage).toContain('aria-label="회의록 이메일 보내기"');
  expect(detailPage).toContain('aria-label="회의록 더보기"');
  expect(detailPage).toContain("삭제하기");
  expect(detailPage).toContain("const [zoomControlsBottomPx, setZoomControlsBottomPx] =");
  expect(detailPage).toContain(
    "React.useState<number>(DEFAULT_ZOOM_CONTROLS_BOTTOM_PX);",
  );
  expect(detailPage).not.toContain("documentTopOffsetPx");
  expect(previewPage).toContain("AppPageHeader");
  expect(previewPage).toContain("AppPageContent");
  expect(previewPage).toContain("AppBottomActionBar");
  expect(previewPage).toContain('title="AI Summary"');
  expect(previewPage).toContain("회의록이 생성되었습니다.");
  expect(previewPage).toContain("/assets/generated-detail/ai-edit.svg");
  expect(previewPage).toContain("/assets/generated-detail/pencil-line.svg");
  expect(previewPage).toContain('data-testid="generated-detail-content"');
  expect(previewPage).toContain("meetingService.getMeeting");
  expect(previewPage).toContain("MeetingPaper");
  expect(previewPage).toContain("navigate(\"/records\", { replace: true })");
  expect(generatingPage).toContain("navigate('/meeting/preview', { state: { minutesId");
  expect(templateSelectionPage).toContain("AppBottomActionBar");
  expect(appPageLayout).toContain("AppBottomActionBar");

  expect(mainLayout).toContain("<BottomNavigation />");
  expect(mainLayout).not.toContain("hideNavPaths");
  expect(bottomNavigationHiddenRoutes).not.toContain('"path": "/records"');
  expect(bottomNavigationHiddenRoutes).toContain('"path": "/meetings/detail/:id"');
  expect(recordsPage).toContain('placeholder="회의 검색"');
  expect(recordsPage).toContain("pb-[6rem]");
  expect(recordsPage).toContain('/assets/records/search-md.svg');
  expect(recordsPage).toContain("검색 결과가 없습니다");
  expect(recordsPage).toContain("openMenuId");
  expect(recordsPage).toContain("AppPageHeader");
  expect(recordsPage).toContain("AppPageContent");
  expect(recordsPage).not.toContain("max-w-[var(--app-header-inner-max)]");
  expect(recordsPage).not.toContain("max-w-[var(--app-list-max)]");
  expect(recordsPage).toContain('data-testid="records-list-content"');
  expect(recordsPage).not.toContain("max-w-[22.5rem]");

  expect(indexCss).toContain("--app-page-padding: 1.25rem");
  expect(indexCss).toContain("--app-content-max: 22.5rem");
  expect(indexCss).toContain("--app-header-inner-max: var(--app-content-max)");
  expect(indexCss).toContain("--app-list-max: var(--app-content-max)");
  expect(indexCss).toContain("--app-article-max: var(--app-content-max)");
  expect(indexCss).toContain("--app-document-max: var(--app-content-max)");
  expect(indexCss).toContain("--app-content-max: 40rem");
  expect(indexCss).toContain("--app-content-max: 48rem");
  expect(indexCss).toContain("--app-content-max: 56rem");
  expect(indexCss).toContain("@media (min-width: 48rem)");
  expect(indexCss).toContain("@media (min-width: 64rem)");
  expect(indexCss).toContain("@media (min-width: 90rem)");

  expect(meetingCard).toContain('aria-label="회의록 저장"');
  expect(meetingCard).toContain('aria-label="회의록 이메일 보내기"');
  expect(meetingCard).toContain('aria-label="회의록 더보기"');
  expect(meetingCard).toContain('/assets/records/calendar-dots.svg');
  expect(meetingCard).toContain('/assets/records/download-01.svg');
  expect(meetingCard).toContain('/assets/records/mail-02.svg');
  expect(meetingCard).toContain('/assets/records/trash-01.svg');
  expect(meetingCard).toContain("삭제하기");
  expect(meetingCard).not.toContain("onEdit");

  expect(minutesDeleteModal).toContain("max-w-[20.5rem]");
  expect(minutesDeleteModal).toContain("rounded-2xl");
  expect(minutesDeleteModal).toContain("#F04438");
  expect(minutesDeleteModal).toContain("h-[55px]");
  expect(minutesDeleteModal).toContain("닫기");
  expect(minutesDeleteModal).not.toContain("from '../ui/Modal'");

  expect(downloadModal).toContain("max-w-[20.5rem]");
  expect(downloadModal).toContain("rounded-2xl");
  expect(downloadModal).toContain("#F8FAFC");
  expect(downloadModal).toContain("#EEF2F6");
  expect(downloadModal).toContain("/assets/download/file-text.svg");
  expect(downloadModal).toContain("/assets/download/file-type-doc.svg");
  expect(downloadModal).toContain("/assets/download/file-type-pdf.svg");
  expect(downloadModal).toContain("/assets/download/file-type-hwp.svg");
  expect(downloadModal).toContain("다운로드 모달 닫기");
  expect(downloadModal).toContain("워드 파일 다운로드");
  expect(downloadModal).toContain("PDF 파일 다운로드");
  expect(downloadModal).toContain("한글오피스 파일 다운로드");
  expect(downloadModal).not.toContain("from '../ui/Modal'");

  expect(minutesEmailModal).toContain("max-w-[20.5rem]");
  expect(minutesEmailModal).toContain("h-[3.6875rem]");
  expect(minutesEmailModal).toContain("h-[3.4375rem]");
  expect(minutesEmailModal).toContain("rounded-[1rem]");
  expect(minutesEmailModal).toContain("#F8FAFC");
  expect(minutesEmailModal).toContain("#EEF2F6");
  expect(minutesEmailModal).toContain("#2B7FFF");
  expect(minutesEmailModal).toContain("/assets/email/file-text.svg");
  expect(minutesEmailModal).toContain("/assets/email/modal-close.svg");
  expect(minutesEmailModal).toContain("/assets/email/chip-remove.svg");
  expect(minutesEmailModal).toContain("/assets/email/check-circle.svg");
  expect(minutesEmailModal).toContain("이메일 모달 닫기");
  expect(minutesEmailModal).toContain("메일 전송 완료");
  expect(minutesEmailModal).not.toContain("../ui/Modal");
  expect(minutesActionsHook).toContain("emailSendResult");
  expect(minutesActionsHook).toContain("closeEmailSuccess");
  expect(minutesActionsHook).not.toContain("메일 전송 완료: 요청");
});

test("@minutes-records-category-url-filter combines URL keyword category and pagination", async ({
  page,
}) => {
  const minutesRequests: MinutesListRequestLog[] = [];

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockPaginatedRecordsApi(page, minutesRequests);

  await page.goto("/records?keyword=주인국&categoryId=101&page=2", {
    waitUntil: "domcontentloaded",
  });

  await expect(page.getByPlaceholder("회의 검색")).toHaveValue("주인국");
  await expect(page.getByRole("button", { name: "기획" })).toHaveClass(/bg-\[#2B7FFF\]/);

  await expect.poll(() => {
    const latestRequest = minutesRequests[minutesRequests.length - 1];
    return latestRequest
      ? `${latestRequest.keyword}:${latestRequest.categoryId}:${latestRequest.page}:${latestRequest.size}`
      : "";
  }).toBe("주인국:101:1:5");

  await page.getByRole("button", { name: "리뷰" }).click();
  await expect.poll(() => page.url()).toContain("keyword=%EC%A3%BC%EC%9D%B8%EA%B5%AD");
  expect(page.url()).toContain("categoryId=102");
  expect(page.url()).not.toContain("page=");

  await page.getByPlaceholder("회의 검색").fill("신규");
  await expect.poll(() => page.url()).toContain("keyword=%EC%8B%A0%EA%B7%9C");
  expect(page.url()).toContain("categoryId=102");
  expect(page.url()).not.toContain("page=");
});

test("@minutes-records-korean-ime keeps composing text local until composition ends", async ({
  page,
}) => {
  const minutesRequests: MinutesListRequestLog[] = [];

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockPaginatedRecordsApi(page, minutesRequests);

  await page.goto("/records?categoryId=101&page=2", {
    waitUntil: "domcontentloaded",
  });

  const searchInput = page.getByPlaceholder("회의 검색");

  await expect(searchInput).toHaveValue("");
  await expect.poll(() => {
    const latestRequest = minutesRequests[minutesRequests.length - 1];
    return latestRequest
      ? `${latestRequest.keyword}:${latestRequest.categoryId}:${latestRequest.page}:${latestRequest.size}`
      : "";
  }).toBe(":101:1:5");
  const requestCountBeforeComposition = minutesRequests.length;

  await searchInput.evaluate((element) => {
    const input = element as HTMLInputElement;
    const setNativeValue = Object.getOwnPropertyDescriptor(
      window.HTMLInputElement.prototype,
      "value",
    )?.set;

    input.dispatchEvent(new CompositionEvent("compositionstart", { bubbles: true }));
    setNativeValue?.call(input, "ㄴ");
    input.dispatchEvent(new InputEvent("input", {
      bubbles: true,
      data: "ㄴ",
      inputType: "insertCompositionText",
      isComposing: true,
    }));
    setNativeValue?.call(input, "노");
    input.dispatchEvent(new InputEvent("input", {
      bubbles: true,
      data: "노",
      inputType: "insertCompositionText",
      isComposing: true,
    }));
  });

  await expect(searchInput).toHaveValue("노");
  expect(page.url()).toContain("categoryId=101");
  expect(page.url()).toContain("page=2");
  expect(page.url()).not.toContain("keyword=");
  expect(minutesRequests).toHaveLength(requestCountBeforeComposition);

  await searchInput.evaluate((element) => {
    const input = element as HTMLInputElement;
    const setNativeValue = Object.getOwnPropertyDescriptor(
      window.HTMLInputElement.prototype,
      "value",
    )?.set;

    setNativeValue?.call(input, "녹");
    input.dispatchEvent(new CompositionEvent("compositionend", {
      bubbles: true,
      data: "녹",
    }));
  });

  await expect(searchInput).toHaveValue("녹");
  await expect.poll(() => page.url()).toContain("keyword=%EB%85%B9");
  expect(page.url()).toContain("categoryId=101");
  expect(page.url()).not.toContain("page=");

  await expect.poll(() => {
    const latestRequest = minutesRequests[minutesRequests.length - 1];
    return latestRequest
      ? `${latestRequest.keyword}:${latestRequest.categoryId}:${latestRequest.page}:${latestRequest.size}`
      : "";
  }).toBe("녹:101:0:5");
});

test("@minutes-records-space source guards URL sync from trimming editor text", async () => {
  const recordsPage = readSource("pages/records/MeetingRecordsPage.tsx");

  expect(recordsPage).toContain("keywordInputValue.trim() === currentKeyword");
});

test("@minutes-records-space preserves one trailing space after Korean composition", async ({
  page,
}) => {
  const minutesRequests: MinutesListRequestLog[] = [];

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockPaginatedRecordsApi(page, minutesRequests);

  await page.goto("/records?categoryId=101&page=2", {
    waitUntil: "domcontentloaded",
  });

  const searchInput = page.getByPlaceholder("회의 검색");

  await expect(searchInput).toHaveValue("");
  await expect.poll(() => {
    const latestRequest = minutesRequests[minutesRequests.length - 1];
    return latestRequest
      ? `${latestRequest.keyword}:${latestRequest.categoryId}:${latestRequest.page}:${latestRequest.size}`
      : "";
  }).toBe(":101:1:5");

  await searchInput.fill("녹");
  await searchInput.press("Space");

  await expect(searchInput).toHaveValue("녹 ");

  await searchInput.evaluate((element) => {
    const input = element as HTMLInputElement;
    const setNativeValue = Object.getOwnPropertyDescriptor(
      window.HTMLInputElement.prototype,
      "value",
    )?.set;

    setNativeValue?.call(input, "녹 음");
    input.dispatchEvent(new InputEvent("input", {
      bubbles: true,
      data: "음",
      inputType: "insertText",
    }));
  });

  await expect(searchInput).toHaveValue("녹 음");
  await expect.poll(() => new URL(page.url()).searchParams.get("keyword")).toBe("녹 음");
  const currentUrl = new URL(page.url());
  expect(currentUrl.searchParams.get("categoryId")).toBe("101");
  expect(currentUrl.searchParams.has("page")).toBe(false);

  await expect.poll(() => {
    const latestRequest = minutesRequests[minutesRequests.length - 1];
    return latestRequest
      ? `${latestRequest.keyword}:${latestRequest.categoryId}:${latestRequest.page}:${latestRequest.size}`
      : "";
  }).toBe("녹 음:101:0:5");
});

test("@minutes-records-pagination shows five page numbers and resets search to first page", async ({
  page,
}) => {
  const minutesRequests: MinutesListRequestLog[] = [];

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockPaginatedRecordsApi(page, minutesRequests);

  await page.goto("/records", { waitUntil: "domcontentloaded" });

  await expect(page.getByText("회의 기록 1")).toBeVisible();
  await expect(page.getByRole("button", { name: "이전 페이지" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "다음 페이지" })).toBeEnabled();
  await expect(page.getByRole("button", { name: "1 페이지" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("button", { name: "5 페이지" })).toBeVisible();
  await expect(page.getByRole("button", { name: "6 페이지" })).toHaveCount(0);

  await page.getByRole("button", { name: "5 페이지" }).click();
  await expect(page.getByRole("button", { name: "5 페이지" })).toHaveAttribute("aria-current", "page");

  await page.getByRole("button", { name: "다음 페이지" }).click();
  await expect(page.getByText("회의 기록 26")).toBeVisible();
  await expect(page.getByRole("button", { name: "6 페이지" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("button", { name: "10 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "다음 페이지" })).toBeDisabled();

  await page.getByPlaceholder("회의 검색").fill("검색어");

  await expect.poll(() => {
    const latestRequest = minutesRequests[minutesRequests.length - 1];
    return latestRequest ? `${latestRequest.keyword}:${latestRequest.page}:${latestRequest.size}` : "";
  }).toBe("검색어:0:5");
  await expect(page.getByText("검색 결과가 없습니다")).toBeVisible();
  await expect(page.getByRole("button", { name: "이전 페이지" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "1 페이지" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("button", { name: "2 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "5 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "다음 페이지" })).toBeDisabled();
});

test("@minutes-responsive records and detail use full-bleed headers and centered desktop content", async ({
  page,
}) => {
  await seedAuth(page);
  await mockRecordsApi(page);

  for (const viewport of [
    { width: 375, height: 812 },
    { width: 1440, height: 810 },
    { width: 1920, height: 1080 },
  ]) {
    await page.setViewportSize(viewport);

    await page.goto("/records", { waitUntil: "domcontentloaded" });
    await expect(page.getByRole("heading", { name: "회의 기록" })).toBeVisible();
    await expectFullBleedHeader(page);
    await expectCenteredContent(page, "records-list-content", viewport.width >= 1440 ? 896 : 360);

    await page.goto("/meetings/detail/minutes-ui-1", { waitUntil: "domcontentloaded" });
    await expect(page.getByRole("heading", { name: "회의록" })).toBeVisible();
    await expectFullBleedHeader(page);
    await expectCenteredContent(page, "meeting-detail-content", viewport.width >= 1440 ? 896 : 360);
    await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();
  }
});

test("@minutes-mobile-layout storage records tables expose visual columns at 375px", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  const documentDownloadRequests: string[] = [];
  const transcriptSourceDownloadRequests: string[] = [];
  const minutesListRequests: number[] = [];
  await mockRecordsApi(page, documentDownloadRequests, transcriptSourceDownloadRequests, minutesListRequests);

  await page.goto("/records/audio", { waitUntil: "domcontentloaded" });
  await expect(page.getByRole("heading", { name: "음성 회의록 목록" })).toBeVisible();
  await expect(page.getByTestId("records-header-duration")).toContainText("길이");
  await expect(page.getByText("음성파일")).toHaveCount(0);
  await expect(page.getByTestId("records-column-duration").first()).toContainText("00:05:00");

  const durationBox = await page.getByTestId("records-column-duration").first().boundingBox();
  const audioDownloadBox = await page.getByTestId("records-column-audio-download").first().boundingBox();

  expect(durationBox).not.toBeNull();
  expect(audioDownloadBox).not.toBeNull();
  if (!durationBox || !audioDownloadBox) {
    throw new Error("missing audio table column boxes");
  }
  expect(audioDownloadBox.x).toBeGreaterThanOrEqual(durationBox.x + durationBox.width - 1);

  const audioDownload = page.waitForEvent("download");
  await page
    .getByTestId("records-column-audio-download")
    .first()
    .getByRole("button", { name: "주인국 업무 마무리 일정 보고 녹음 다운로드" })
    .click();
  const audioFile = await audioDownload;
  expect(audioFile.suggestedFilename()).toBe("recording-minutes-ui-session-1.webm");

  await page.goto("/records/documents", { waitUntil: "domcontentloaded" });
  await expect(page.getByRole("heading", { name: "회의록 문서 목록" })).toBeVisible();
  await expect(page.getByTestId("records-header-download")).toContainText("다운로드");
  await expect(page.getByTestId("records-header-transcript-source")).toContainText("회의전사 원본");
  await expect(page.getByTestId("records-header-size")).toContainText("용량");
  await expect(page.getByTestId("records-column-size").first()).toContainText("1.5 KB");

  const documentTableMetrics = await page.getByTestId("records-compact-scroll").evaluate((node) => ({
    clientWidth: node.clientWidth,
    scrollWidth: node.scrollWidth,
  }));
  expect(documentTableMetrics.scrollWidth).toBeGreaterThan(documentTableMetrics.clientWidth);

  const documentHeaderRects = await page.evaluate(() => {
    const keys = ["download", "transcript-source", "size"];
    return keys.map((key) => {
      const element = document.querySelector(`[data-testid="records-header-${key}"]`);
      if (!element) {
        throw new Error(`missing records header ${key}`);
      }
      const rect = element.getBoundingClientRect();
      return {
        left: rect.left,
        right: rect.right,
      };
    });
  });

  expect(documentHeaderRects[0].right).toBeLessThanOrEqual(documentHeaderRects[1].left + 0.5);
  expect(documentHeaderRects[1].right).toBeLessThanOrEqual(documentHeaderRects[2].left + 0.5);

  await page
    .getByTestId("records-column-download")
    .first()
    .getByRole("button", { name: "주인국 업무 마무리 일정 보고 문서 다운로드" })
    .click();
  const documentDialog = page.getByRole("dialog", { name: "다운로드" });
  await expect(documentDialog).toBeVisible();

  const documentDownload = page.waitForEvent("download");
  await documentDialog.getByRole("button", { name: "한글오피스 파일 다운로드" }).click();
  const documentFile = await documentDownload;
  expect(documentFile.suggestedFilename()).toBe("주인국 업무 마무리_2603040900.hwp");
  expect(documentDownloadRequests).toContain("HWP");
  await expect(page.getByTestId("records-column-size").first()).toContainText("2.0 KB");
  expect(minutesListRequests.length).toBeGreaterThanOrEqual(2);

  const transcriptDownload = page.waitForEvent("download");
  await page
    .getByTestId("records-column-transcript-source")
    .first()
    .getByRole("button", { name: "주인국 업무 마무리 일정 보고 회의 전사 원본 다운로드" })
    .click();
  const transcriptFile = await transcriptDownload;
  expect(transcriptFile.suggestedFilename()).toBe("minutes-ui-1-transcript.txt");
  expect(transcriptSourceDownloadRequests).toEqual(["minutes-ui-1"]);
  await expect(page.getByTestId("records-column-size").first()).toContainText("3.0 KB");
});

test("@minutes-mobile-layout detail page matches mobile design at 375px", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockRecordsApi(page);

  await page.goto("/meetings/detail/minutes-ui-1", { waitUntil: "domcontentloaded" });

  await expect(page.getByTestId("bottom-navigation")).toHaveCount(0);
  await expect(page.getByRole("heading", { name: "회의록" })).toBeVisible();
  await expect(page.getByRole("button", { name: "뒤로가기" })).toBeVisible();
  await expect(
    page.locator("section").getByRole("heading", {
      name: "주인국 업무 마무리 일정 보고",
    }),
  ).toBeVisible();
  const detailSummary = page.locator("section").first();
  await expect(detailSummary.getByText("2026-03-04")).toBeVisible();
  await expect(detailSummary.getByText("홍길동")).toBeVisible();
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  const editButton = page.getByRole("button", { name: "회의록 수정" });
  const downloadButton = page.getByRole("button", { name: "회의록 저장" });
  const emailButton = page.getByRole("button", { name: "회의록 이메일 보내기" });
  const overflowButton = page.getByRole("button", { name: "회의록 더보기" });

  await expect(editButton).toBeVisible();
  await expect(downloadButton).toBeVisible();
  await expect(emailButton).toBeVisible();
  await expect(overflowButton).toBeVisible();

  const editBox = await editButton.boundingBox();
  const downloadBox = await downloadButton.boundingBox();
  const emailBox = await emailButton.boundingBox();

  expect(editBox).not.toBeNull();
  expect(downloadBox).not.toBeNull();
  expect(emailBox).not.toBeNull();

  if (!editBox || !downloadBox || !emailBox) {
    throw new Error("missing detail action boxes");
  }

  expect(downloadBox.x - (editBox.x + editBox.width)).toBeGreaterThanOrEqual(8);
  expect(emailBox.x - (downloadBox.x + downloadBox.width)).toBeGreaterThanOrEqual(8);

  await overflowButton.click();
  await expect(page.getByRole("button", { name: "삭제하기" })).toBeVisible();
  await page.getByRole("button", { name: "삭제하기" }).click();
  await expect(page.getByText("회의록 삭제")).toBeVisible();

  await page.getByRole("button", { name: "닫기" }).click();
  await downloadButton.click();
  await expect(page.getByRole("dialog", { name: "다운로드" })).toBeVisible();

  await page.getByRole("button", { name: "다운로드 모달 닫기" }).click();
  await emailButton.click();
  await expect(page.getByRole("dialog", { name: "이메일 보내기" })).toBeVisible();
});

test("@minutes-mobile-layout records email modal and success match design at 375px", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockRecordsApi(page);

  await page.goto("/records", { waitUntil: "domcontentloaded" });
  await page.getByRole("button", { name: "회의록 이메일 보내기" }).click();

  const dialog = page.getByRole("dialog", { name: "이메일 보내기" });
  await expect(dialog).toBeVisible();
  await expect(dialog).toContainText("주인국 업무 마무리 일정 보고");
  await expect(dialog.getByText("이메일", { exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "이메일 모달 닫기" })).toBeVisible();

  const sendButton = dialog.getByRole("button", { name: "전송하기" });
  await expect(dialog.getByText("추가된 이메일이 없습니다.")).toBeVisible();
  await expect(sendButton).toBeDisabled();

  await dialog.getByPlaceholder("입력 후 Enter").fill("recipient@example.com");
  await dialog.getByRole("button", { name: "이메일 추가" }).click();

  await expect(dialog.getByText("recipient@example.com")).toBeVisible();
  await expect(dialog.getByRole("button", { name: "recipient@example.com 삭제" })).toBeVisible();
  await expect(sendButton).toBeEnabled();

  const dialogBox = await dialog.boundingBox();
  const inputBox = await dialog.getByPlaceholder("입력 후 Enter").boundingBox();
  const addBox = await dialog.getByRole("button", { name: "이메일 추가" }).boundingBox();
  const cancelBox = await dialog.getByRole("button", { name: "취소" }).boundingBox();
  const sendBox = await sendButton.boundingBox();

  expect(dialogBox).not.toBeNull();
  expect(inputBox).not.toBeNull();
  expect(addBox).not.toBeNull();
  expect(cancelBox).not.toBeNull();
  expect(sendBox).not.toBeNull();

  if (!dialogBox || !inputBox || !addBox || !cancelBox || !sendBox) {
    throw new Error("missing email modal boxes");
  }

  expect(dialogBox.width).toBeLessThanOrEqual(328);
  expect(addBox.x - (inputBox.x + inputBox.width)).toBeGreaterThanOrEqual(4);
  expect(sendBox.x - (cancelBox.x + cancelBox.width)).toBeGreaterThanOrEqual(12);

  await sendButton.click();

  const successDialog = page.getByRole("dialog", { name: "메일 전송 완료" });
  await expect(successDialog).toBeVisible();
  await expect(successDialog).toContainText("요청 1건 중 성공 1건, 실패 0건");
  await expect(successDialog.getByRole("button", { name: "확인" })).toBeVisible();

  const successBox = await successDialog.boundingBox();
  expect(successBox).not.toBeNull();
  if (!successBox) {
    throw new Error("missing email success modal box");
  }
  expect(successBox.width).toBeLessThanOrEqual(328);
});

test("@minutes-mobile-layout records download modal matches design at 375px", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  const documentDownloadRequests: string[] = [];
  await mockRecordsApi(page, documentDownloadRequests);

  await page.goto("/records", { waitUntil: "domcontentloaded" });
  await page.getByRole("button", { name: "회의록 저장" }).click();

  const dialog = page.getByRole("dialog", { name: "다운로드" });
  await expect(dialog).toBeVisible();
  await expect(dialog).toContainText("주인국 업무 마무리 일정 보고");
  await expect(dialog).toContainText("다운로드 형식을 선택하세요");

  const wordButton = dialog.getByRole("button", { name: "워드 파일 다운로드" });
  const pdfButton = dialog.getByRole("button", { name: "PDF 파일 다운로드" });
  const hwpButton = dialog.getByRole("button", { name: "한글오피스 파일 다운로드" });

  await expect(page.getByRole("button", { name: "다운로드 모달 닫기" })).toBeVisible();
  await expect(wordButton).toBeVisible();
  await expect(pdfButton).toBeVisible();
  await expect(hwpButton).toBeVisible();
  await expect(hwpButton).toBeEnabled();
  await expect(dialog.getByRole("button", { name: "취소" })).toHaveCount(0);

  const dialogBox = await dialog.boundingBox();
  const wordBox = await wordButton.boundingBox();
  const pdfBox = await pdfButton.boundingBox();
  const hwpBox = await hwpButton.boundingBox();

  expect(dialogBox).not.toBeNull();
  expect(wordBox).not.toBeNull();
  expect(pdfBox).not.toBeNull();
  expect(hwpBox).not.toBeNull();

  if (!dialogBox || !wordBox || !pdfBox || !hwpBox) {
    throw new Error("missing download modal boxes");
  }

  expect(dialogBox.width).toBeLessThanOrEqual(328);
  expect(pdfBox.y - (wordBox.y + wordBox.height)).toBeGreaterThanOrEqual(12);
  expect(hwpBox.y - (pdfBox.y + pdfBox.height)).toBeGreaterThanOrEqual(12);

  const download = page.waitForEvent("download");
  await hwpButton.click();
  const hwpDownload = await download;

  expect(documentDownloadRequests).toContain("HWP");
  expect(hwpDownload.suggestedFilename()).toMatch(/\.hwp$/);
});

test("@minutes-mobile-layout records card keeps detail and actions separated at 375px", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockRecordsApi(page);

  await page.goto("/records", { waitUntil: "domcontentloaded" });
  await expect(page.getByText("주인국 업무 마무리 일정 보고")).toBeVisible();
  await expect(page.getByTestId("bottom-navigation")).toBeVisible();

  const detailButton = page.getByRole("button", { name: "상세보기" });
  const downloadButton = page.getByRole("button", { name: "회의록 저장" });
  const emailButton = page.getByRole("button", { name: "회의록 이메일 보내기" });
  const overflowButton = page.getByRole("button", { name: "회의록 더보기" });
  const detailBox = await detailButton.boundingBox();
  const downloadBox = await downloadButton.boundingBox();
  const emailBox = await emailButton.boundingBox();
  const overflowBox = await overflowButton.boundingBox();

  expect(detailBox).not.toBeNull();
  expect(downloadBox).not.toBeNull();
  expect(emailBox).not.toBeNull();
  expect(overflowBox).not.toBeNull();

  if (!detailBox || !downloadBox || !emailBox || !overflowBox) {
    throw new Error("missing action button boxes");
  }

  expect(downloadBox.x - (detailBox.x + detailBox.width)).toBeGreaterThanOrEqual(8);
  expect(emailBox.x - (downloadBox.x + downloadBox.width)).toBeGreaterThanOrEqual(8);

  await expect(page.getByRole("button", { name: "수정" })).toHaveCount(0);

  await overflowButton.click();
  await expect(page.getByRole("button", { name: "삭제하기" })).toBeVisible();
  await page.getByRole("button", { name: "삭제하기" }).click();
  await expect(page.getByText("회의록 삭제")).toBeVisible();
  await expect(page.getByText("삭제된 데이터는 복구할 수 없습니다.")).toBeVisible();
  await expect(page.getByRole("button", { name: "닫기" })).toBeVisible();
  await expect(page.getByRole("button", { name: "취소" })).toHaveCount(0);
});

test("@minutes-mobile-layout records empty search state matches design", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockRecordsApi(page);

  await page.goto("/records", { waitUntil: "domcontentloaded" });
  await page.getByPlaceholder("회의 검색").fill("내용");

  await expect(page.getByText("검색 결과가 없습니다")).toBeVisible();
  await expect(page.getByText("No Results Found")).toHaveCount(0);
  await expect(page.getByText("해당 검색어와 일치하는 회의록이 없습니다.")).toHaveCount(0);
});

test("@minutes-mobile-layout source contract for centered mobile CTA wrappers", async () => {
  const creditPurchasePage = readSource("pages/credit/CreditPurchasePage.tsx");
  const mainPage = readSource("pages/main/index.tsx");
  const templateForm = readSource("pages/templates/components/TemplateForm.tsx");

  expect(creditPurchasePage).toContain('data-testid="credit-purchase-mobile-cta"');

  expect(mainPage).toContain('data-testid="main-shortcuts-mobile-actions"');

  expect(templateForm).toContain(
    "data-testid={isInlineActionLayout ? 'template-form-inline-mobile-actions' : 'template-form-mobile-actions'}",
  );
});

test("@template-form source contract excludes meeting date and author instruction controls", async () => {
  const templateForm = readSource("pages/templates/components/TemplateForm.tsx");
  const templateHook = readSource("pages/templates/hooks/useTemplateForm.ts");
  const templateTypes = readSource("types.ts");
  const templateApi = readSource("api/modules/templates.ts");

  expect(templateForm).not.toContain('data-testid={`section-instruction-${field.key}`}');
  expect(templateForm).not.toContain("key: 'useMeetingDate' as const");
  expect(templateForm).not.toContain("key: 'useAuthor' as const");
  expect(templateForm).toContain("작성 지침");
  expect(templateForm).toContain("작성 지침 안내");
  expect(templateForm).not.toContain("작성 지침 보기");
  expect(templateForm).not.toContain("작성 지침 숨기기");
  expect(templateForm).not.toContain('<label className="block text-[11px] font-bold text-gray-400 uppercase tracking-widest ml-1 mb-2">');
  expect(templateForm).toContain('data-testid="section-instruction-toggle-useTitle"');
  expect(templateForm).toContain('data-testid={`section-instruction-toggle-${section.id}`}');

  expect(templateHook).not.toContain("useAuthor: template?.fieldInstructions?.useAuthor || ''");
  expect(templateHook).not.toContain("useMeetingDate: template?.fieldInstructions?.useMeetingDate || ''");
  expect(templateHook).toContain("instructionVisibility");

  expect(templateTypes).not.toContain("| 'useAuthor'");
  expect(templateTypes).not.toContain("| 'useMeetingDate'");

  expect(templateApi).not.toContain('instruction: fieldInstructions[definition.flagKey],');
});

test("@minutes-mobile-layout runtime contract for centered mobile CTA wrappers", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockRecordsApi(page);

  const routeExpectations = [
    {
      path: "/credit/purchase",
      wrapperTestId: "credit-purchase-mobile-cta",
      buttonName: "결제 확정",
      shouldAssertCentered: true,
    },
    {
      path: "/main",
      wrapperTestId: "main-shortcuts-mobile-actions",
      buttonName: "회의 시작",
      shouldAssertCentered: true,
    },
    {
      path: "/templates/new",
      wrapperTestId: "template-form-mobile-actions",
      buttonName: "저장",
      shouldAssertCentered: false,
    },
    {
      path: "/templates/14/edit",
      wrapperTestId: "template-form-inline-mobile-actions",
      buttonName: "저장",
      shouldAssertCentered: false,
    },
  ] as const;

  for (const routeExpectation of routeExpectations) {
    await page.goto(routeExpectation.path);
    const wrapper = page.getByTestId(routeExpectation.wrapperTestId);
    await expect(wrapper).toBeVisible();
    const actionButton =
      routeExpectation.path === "/main"
        ? wrapper.getByRole("button", { name: routeExpectation.buttonName })
        : page.getByRole("button", { name: routeExpectation.buttonName });

    await expect(actionButton).toBeVisible();
    await wrapper.scrollIntoViewIfNeeded();

    const wrapperBox = await wrapper.boundingBox();

    expect(wrapperBox).not.toBeNull();

    if (!wrapperBox) {
      throw new Error(`missing bounding boxes for ${routeExpectation.path}`);
    }

    if (routeExpectation.shouldAssertCentered) {
      const wrapperCenter = wrapperBox.x + wrapperBox.width / 2;
      const viewportCenter = 375 / 2;

      expect(Math.abs(wrapperCenter - viewportCenter)).toBeLessThanOrEqual(12);
    }

    if (routeExpectation.path === "/main") {
      const bottomNavigationBox = await page
        .getByTestId("bottom-navigation")
        .boundingBox();

      expect(bottomNavigationBox).not.toBeNull();

      if (!bottomNavigationBox) {
        throw new Error("missing bottom navigation on /main");
      }

      const overlapsBottomNavigation =
        wrapperBox.x < bottomNavigationBox.x + bottomNavigationBox.width &&
        wrapperBox.x + wrapperBox.width > bottomNavigationBox.x &&
        wrapperBox.y < bottomNavigationBox.y + bottomNavigationBox.height &&
        wrapperBox.y + wrapperBox.height > bottomNavigationBox.y;

      expect(overlapsBottomNavigation).toBe(false);
    } else {
      await expect(page.getByTestId("bottom-navigation")).toHaveCount(0);
    }
  }
});
