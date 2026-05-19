import { test, expect, Page, Route, TestInfo } from "@playwright/test";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

const readSource = (relativePath: string): string =>
  readFileSync(join(reactRoot, relativePath), "utf8");

const pagedMeetingId = "pagination-margin-detail";
const templateId = "pagination-template";
const repeatedText =
  "콘텐츠 다채널 자동 생성을 위한 초안 시스템 기획 내용을 검증합니다. 페이지 하단과 다음 페이지 상단의 물리 여백이 같은 기준으로 유지되어야 합니다. ";

const pagedMeetingEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: {
    id: pagedMeetingId,
    sessionId: `session-${pagedMeetingId}`,
    title: "2페이지 이후 상하 여백 검증 회의",
    meetingAt: "2026-05-15T09:00:00",
    summary: repeatedText.repeat(36),
    meetingOverview: repeatedText.repeat(18),
    meetingContent: repeatedText.repeat(92),
    remarks: repeatedText.repeat(20),
    participants: ["검증자", "작성자", "참석자 A", "참석자 B"],
    decisions: Array.from(
      { length: 12 },
      (_, index) => `결정 사항 ${index + 1}. ${repeatedText.repeat(2)}`,
    ),
    schedules: [],
    templateId,
    templateName: "페이지 여백 검증 템플릿",
    departmentName: "QA",
    author: "검증자",
    sectionOrders: [
      "summary",
      "meetingOverview",
      "meetingContent",
      "decisions",
      "remarks",
      "participants",
    ],
    customFields: {},
    logoPosition: "top-left",
    companyHeaderCenterText: "회의 기록 문서",
    documentSeparatorStyle: "DASHED",
    emailRecipients: [],
    createdById: 9,
    createdAt: "2026-05-15T10:00:00.000Z",
  },
};

const templateEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: {
    count: 1,
    next: null,
    previous: null,
    results: [
      {
        id: templateId,
        name: "페이지 여백 검증 템플릿",
        description: "",
        useMeetingDate: true,
        useAuthor: true,
        useMeetingOverview: true,
        useParticipants: true,
        useSummary: true,
        useMeetingContent: true,
        useDecisions: true,
        useFutureSchedule: false,
        fieldsSchemaJson: [],
        ordersJson: [
          "summary",
          "meetingOverview",
          "meetingContent",
          "decisions",
          "remarks",
          "participants",
        ],
        logoPosition: "top-left",
        companyHeaderCenterText: "회의 기록 문서",
        documentSeparatorStyle: "DASHED",
      },
    ],
  },
};

async function seedPaginationAuth(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "test-access-token");
    localStorage.setItem("refreshToken", "test-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "9",
        name: "검증자",
        email: "pagination@test.dev",
      }),
    );
  });
}

async function mockPaginationApi(page: Page): Promise<void> {
  await page.route("**/api/v1/**", async (route: Route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;

    if (path.endsWith(`/minutes/${pagedMeetingId}`)) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(pagedMeetingEnvelope),
      });
      return;
    }

    if (path.endsWith("/templates")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(templateEnvelope),
      });
      return;
    }

    if (path.endsWith("/users/me/profile")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 9,
            username: "검증자",
            email: "pagination@test.dev",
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
            storageBytes: 0,
            storageExpiresAt: "2027-01-01T00:00:00.000Z",
            createdAt: "2026-01-01T00:00:00.000Z",
            updatedAt: "2026-01-01T00:00:00.000Z",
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

async function capturePageScreenshots(page: Page, testInfo: TestInfo): Promise<void> {
  const pageCount = await page.locator('[data-testid^="meeting-paper-page-"]').count();
  for (let index = 0; index < pageCount; index += 1) {
    await page
      .locator(`[data-testid="meeting-paper-page-${index + 1}"]`)
      .screenshot({ path: testInfo.outputPath(`detail-page-${index + 1}.png`) });
  }
}

test("@minutes-pagination flow pagination contract", async () => {
  const meetingPaper = readSource("pages/meeting/components/MeetingPaper.tsx");

  expect(meetingPaper).toContain("headerText?: string");
  expect(meetingPaper).toContain("footerText?: string");
  expect(meetingPaper).toContain("type PaginationMode = \"legacy\" | \"flow\"");
  expect(meetingPaper).toContain("paginationMode?: PaginationMode");
  expect(meetingPaper).toContain("titleAtomic?: boolean");
  expect(meetingPaper).toContain("MAX_LAYOUT_PASSES = 2");
  expect(meetingPaper).toContain("measurementRulerRef");
  expect(meetingPaper).toContain("firstPageMetaHeightMm");
  expect(meetingPaper).toContain("Never exceed page capacity for normal placement.");
});

test("@minutes-pagination rendered entries expose measured page-break keys", async () => {
  const meetingPaper = readSource("pages/meeting/components/MeetingPaper.tsx");

  expect(meetingPaper).toContain("measureKey: buildEntryMeasureKey");
  expect(meetingPaper).toContain('data-flow-entry-key={entry.measureKey}');
  expect(meetingPaper).toContain("layoutState.entryHeightsMm[measureKey]");
});

test("@minutes-pagination no fixed summary minimum height", async () => {
  const meetingPaper = readSource("pages/meeting/components/MeetingPaper.tsx");
  expect(meetingPaper).not.toContain("min-h-[200px]");
});

test("@minutes-pagination detail page keeps page two and later inside equal physical margins", async ({
  page,
}, testInfo) => {
  await page.setViewportSize({ width: 1440, height: 1400 });
  await seedPaginationAuth(page);
  await mockPaginationApi(page);

  await page.goto(`/meetings/detail/${pagedMeetingId}`);
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();
  await page.waitForFunction(() => {
    const pages = document.querySelectorAll('[data-testid^="meeting-paper-page-"]');
    const measuredEntries = document.querySelectorAll("[data-flow-entry-key]");
    return pages.length > 1 && measuredEntries.length > 0;
  });
  await page.waitForTimeout(250);

  await capturePageScreenshots(page, testInfo);

  const margins = await page.evaluate(() => {
    const pageNodes = Array.from(
      document.querySelectorAll<HTMLElement>('[data-testid^="meeting-paper-page-"]'),
    );

    return pageNodes.map((pageNode, index) => {
      const pageRect = pageNode.getBoundingClientRect();
      const pxPerMm = pageRect.height / 297;
      const entryNodes = Array.from(
        pageNode.querySelectorAll<HTMLElement>("[data-flow-entry-key]"),
      );
      const entryRects = entryNodes.map((entryNode) => entryNode.getBoundingClientRect());
      const firstTop = Math.min(...entryRects.map((rect) => rect.top));
      const lastBottom = Math.max(...entryRects.map((rect) => rect.bottom));

      return {
        pageIndex: index + 1,
        topMarginMm: (firstTop - pageRect.top) / pxPerMm,
        bottomMarginMm: (pageRect.bottom - lastBottom) / pxPerMm,
        entryCount: entryNodes.length,
      };
    });
  });

  expect(margins.length).toBeGreaterThan(1);

  const continuationPages = margins.slice(1);
  for (const margin of continuationPages) {
    expect(margin.entryCount).toBeGreaterThan(0);
    expect(Math.abs(margin.topMarginMm - 28)).toBeLessThanOrEqual(1.2);
    expect(margin.bottomMarginMm).toBeGreaterThanOrEqual(27);
  }

  for (const margin of continuationPages.slice(0, -1)) {
    expect(margin.bottomMarginMm).toBeLessThanOrEqual(38);
  }
});

test("@minutes-pagination no shared a4 primitive dependency in view paper", async () => {
  const meetingPaper = readSource("pages/meeting/components/MeetingPaper.tsx");

  expect(meetingPaper).not.toContain("import { A4PageFrame }");
  expect(meetingPaper).not.toContain("FIRST_PAGE_SECTION_CAPACITY_MM");
});

test("@minutes-pagination removes auto generated phrase", async () => {
  const meetingPaper = readSource("pages/meeting/components/MeetingPaper.tsx");
  expect(meetingPaper).not.toContain("Meeting Flow 자동 생성");
  expect(meetingPaper).not.toContain("회의록 보고서");
});
