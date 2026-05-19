import { test, expect, Page, Route } from "@playwright/test";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

const readSource = (relativePath: string): string =>
  readFileSync(join(reactRoot, relativePath), "utf8");

const meetingId = "axis-lock-detail-1";
const longMeetingId = "axis-lock-detail-long";
const templateId = "701";

const profileEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: {
    id: 9,
    username: "축잠금 테스터",
    email: "axis-lock@test.dev",
    phoneNumber: "010-1111-2222",
  },
};

const walletEnvelope = {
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
};

const templateBody = {
  id: Number(templateId),
  name: "축잠금 템플릿",
  description: "axis lock contract",
  useMeetingDate: true,
  useAuthor: true,
  useMeetingOverview: true,
  useParticipants: true,
  useSummary: true,
  useMeetingContent: true,
  useDecisions: true,
  useFutureSchedule: true,
  fieldsSchemaJson: [],
  ordersJson: [
    "summary",
    "meetingcontent",
    "meetingoverview",
    "participants",
    "decisions",
    "futureschedule",
  ],
  createdAt: "2026-03-05T10:00:00.000Z",
  logoPosition: "top-left",
};

const templatesEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: {
    count: 1,
    next: null,
    previous: null,
    results: [templateBody],
  },
};

const templateEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: templateBody,
};

const buildMeetingBody = (
  id: string,
  overrides: Partial<{
    title: string;
    summary: string;
    meetingOverview: string;
    meetingContent: string;
    participants: string[];
    decisions: string[];
    schedules: { title: string; scheduledAt: string; assignee: string }[];
  }> = {},
) => {
  return {
    id,
    sessionId: `session-${id}`,
    title: "축 잠금 계약 회의",
    meetingAt: "2026-03-05T09:00:00",
    summary: "짧은 요약",
    meetingOverview: "짧은 개요",
    meetingContent: "짧은 본문",
    participants: ["축잠금 테스터", "검증자"],
    decisions: ["결정사항 1"],
    schedules: [] as { title: string; scheduledAt: string; assignee: string }[],
    templateId: Number(templateId),
    templateName: "축잠금 템플릿",
    departmentName: "QA",
    author: "축잠금 테스터",
    sectionOrders: [
      "summary",
      "meetingContent",
      "meetingOverview",
      "participants",
      "decisions",
      "schedules",
    ],
    customFields: {},
    logoPosition: "top-left",
    emailRecipients: ["axis-lock@test.dev"],
    createdById: 9,
    createdAt: "2026-03-05T10:00:00.000Z",
    ...overrides,
  };
};

const singlePageMeetingEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: buildMeetingBody(meetingId),
};

const longParagraph =
  "축소된 A4가 시각적으로는 줄어들어도 상위 스크롤 영역은 원본 페이지 높이를 유지하는지 검증하기 위한 긴 본문입니다. ";

const longMeetingEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: buildMeetingBody(longMeetingId, {
    title: "축 잠금 다중 페이지 계약 회의",
    summary: longParagraph.repeat(20),
    meetingOverview: longParagraph.repeat(18),
    meetingContent: longParagraph.repeat(60),
    participants: [
      "축잠금 테스터",
      "검증자",
      "참가자 A",
      "참가자 B",
      "참가자 C",
    ],
    decisions: Array.from({ length: 10 }, (_, index) => `결정사항 ${index + 1} ${longParagraph.repeat(2)}`),
    schedules: Array.from({ length: 8 }, (_, index) => ({
      title: `후속 일정 ${index + 1} ${longParagraph.repeat(2)}`,
      scheduledAt: `2026-03-${String(index + 10).padStart(2, "0")}T09:00:00`,
      assignee: `담당자 ${index + 1}`,
    })),
  }),
};

const meetingEnvelopesById = {
  [meetingId]: singlePageMeetingEnvelope,
  [longMeetingId]: longMeetingEnvelope,
};

async function mockApi(page: Page): Promise<void> {
  await page.route("**/api/v1/**", async (route: Route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;
    const method = route.request().method();

    if (method !== "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({ errorCode: null, errorMessage: null, body: {} }),
      });
      return;
    }

    if (path.endsWith("/users/me/profile")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(profileEnvelope),
      });
      return;
    }

    if (path.endsWith("/wallet")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(walletEnvelope),
      });
      return;
    }

    const matchedMeetingId = Object.keys(meetingEnvelopesById).find((candidateId) =>
      path.endsWith(`/minutes/${candidateId}`),
    );

    if (matchedMeetingId) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(meetingEnvelopesById[matchedMeetingId as keyof typeof meetingEnvelopesById]),
      });
      return;
    }

    if (path.endsWith(`/templates/${templateId}`)) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(templateEnvelope),
      });
      return;
    }

    if (path.endsWith("/templates")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(templatesEnvelope),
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

async function seedAuth(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "test-access-token");
    localStorage.setItem("refreshToken", "test-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "9",
        name: "축잠금 테스터",
        email: "axis-lock@test.dev",
      }),
    );
  });
}

async function readHorizontalState(page: Page): Promise<{ left: number; maxScrollX: number }> {
  return page.evaluate(() => {
    const container = document.querySelector("main.overflow-auto");
    const boundary = document.querySelector('[data-testid="meeting-paper-scale-boundary"]');

    if (!(container instanceof HTMLElement)) {
      throw new Error("missing scroll container");
    }

    if (!(boundary instanceof HTMLElement)) {
      throw new Error("missing scaled boundary container");
    }

    const maxScrollX = Math.max(
      0,
      Math.ceil(boundary.getBoundingClientRect().width - container.clientWidth),
    );

    return {
      left: container.scrollLeft,
      maxScrollX,
    };
  });
}

async function readDetailVerticalState(
  page: Page,
): Promise<{
  mainClientHeight: number;
  mainScrollHeight: number;
  zoomGap: number;
  viewportGap: number;
  controlsBottomGap: number;
  boundaryTop: number;
  wrapperPaddingTop: number;
}> {
  return page.evaluate(() => {
    const container = document.querySelector("main.overflow-auto");
    const boundary = document.querySelector('[data-testid="meeting-paper-scale-boundary"]');
    const zoomCluster = document.querySelector('[aria-label="Zoom In"]')?.parentElement;
    const wrapper = boundary?.parentElement;

    if (
      !(container instanceof HTMLElement) ||
      !(boundary instanceof HTMLElement) ||
      !(zoomCluster instanceof HTMLElement) ||
      !(wrapper instanceof HTMLElement)
    ) {
      throw new Error("missing detail layout nodes");
    }

    const boundaryRect = boundary.getBoundingClientRect();
    const zoomRect = zoomCluster.getBoundingClientRect();
    const wrapperStyle = window.getComputedStyle(wrapper);

    return {
      mainClientHeight: container.clientHeight,
      mainScrollHeight: container.scrollHeight,
      zoomGap: zoomRect.top - boundaryRect.bottom,
      viewportGap: window.innerHeight - boundaryRect.bottom,
      controlsBottomGap: window.innerHeight - zoomRect.bottom,
      boundaryTop: boundaryRect.top,
      wrapperPaddingTop: Number.parseFloat(wrapperStyle.paddingTop) || 0,
    };
  });
}

async function readDetailScaleLeakState(
  page: Page,
): Promise<{
  mainScrollHeight: number;
  mainPaddingTop: number;
  mainPaddingBottom: number;
  wrapperScrollHeight: number;
  wrapperPaddingBottom: number;
  boundaryHeight: number;
  scaleContainerScrollHeight: number;
  pageCount: number;
}> {
  return page.evaluate(() => {
    const container = document.querySelector("main.overflow-auto");
    const boundary = document.querySelector('[data-testid="meeting-paper-scale-boundary"]');
    const scaleContainer = document.querySelector('[data-testid="meeting-paper-scale-container"]');
    const wrapper = boundary?.parentElement;
    const pageNodes = Array.from(
      document.querySelectorAll('[data-testid^="meeting-paper-page-"]'),
    );

    if (
      !(container instanceof HTMLElement) ||
      !(boundary instanceof HTMLElement) ||
      !(scaleContainer instanceof HTMLElement) ||
      !(wrapper instanceof HTMLElement)
    ) {
      throw new Error("missing scale leak nodes");
    }

    const containerStyle = window.getComputedStyle(container);
    const wrapperStyle = window.getComputedStyle(wrapper);

    return {
      mainScrollHeight: container.scrollHeight,
      mainPaddingTop: Number.parseFloat(containerStyle.paddingTop) || 0,
      mainPaddingBottom: Number.parseFloat(containerStyle.paddingBottom) || 0,
      wrapperScrollHeight: wrapper.scrollHeight,
      wrapperPaddingBottom: Number.parseFloat(wrapperStyle.paddingBottom) || 0,
      boundaryHeight: boundary.getBoundingClientRect().height,
      scaleContainerScrollHeight: scaleContainer.scrollHeight,
      pageCount: pageNodes.length,
    };
  });
}

test("@document-axis-lock detail source contract for boundary alignment", async () => {
  const detailPage = readSource("pages/meeting/detail/index.tsx");
  const useDocumentZoom = readSource("hooks/useDocumentZoom.ts");
  const templatePreviewPage = readSource("pages/templates/TemplatePreviewPage.tsx");
  const previewPage = readSource("pages/meeting/PreviewPage.tsx");
  const meetingPaper = readSource("pages/meeting/components/MeetingPaper.tsx");
  const meetingEditor = readSource("pages/meeting/components/MeetingEditor.tsx");
  const meetingsApi = readSource("api/modules/meetings.ts");
  const separatorUtils = readSource("utils/documentSeparatorStyle.ts");
  const templatePreview = readSource("pages/templates/components/TemplatePreview.tsx");

  expect(detailPage).not.toContain("DocumentViewLayout");
  expect(detailPage).toContain("main.overflow-auto");
  expect(detailPage).toContain("px-[var(--app-page-padding)] py-[1.5rem]");
  expect(detailPage).toContain("AppPageContent");
  expect(detailPage).not.toContain("max-w-[var(--app-document-max)]");
  expect(detailPage).toContain('data-testid="meeting-detail-content"');
  expect(detailPage).toContain("const documentWrapperRef = React.useRef<HTMLDivElement | null>(null);");
  expect(detailPage).toContain("const paperViewportRef = React.useRef<HTMLDivElement | null>(null);");
  expect(detailPage).toContain("const zoomControlsRef = React.useRef<HTMLDivElement | null>(null);");
  expect(detailPage).toContain("const [zoomControlsBottomPx, setZoomControlsBottomPx] =");
  expect(detailPage).toContain("React.useState<number>(DEFAULT_ZOOM_CONTROLS_BOTTOM_PX);");
  expect(detailPage).toContain("MOBILE_ZOOM_CONTROLS_GAP_PX = 24");
  expect(detailPage).toContain("fitToWidth");
  expect(detailPage).toContain('data-testid="detail-paper-viewport"');
  expect(detailPage).toContain("ref={documentWrapperRef}");
  expect(detailPage).toContain("ref={zoomControlsRef}");
  expect(detailPage).toContain("style={{ bottom: `${zoomControlsBottomPx}px` }}");
  expect(detailPage).not.toContain("documentTopOffsetPx");
  expect(detailPage).not.toContain("isViewportFitLayout");
  expect(useDocumentZoom).toContain("fitToWidth");
  expect(useDocumentZoom).toContain("availableWidthPx / A4_WIDTH");
  expect(templatePreviewPage).not.toContain("DocumentViewLayout");
  expect(templatePreviewPage).toContain("AppPageHeader");
  expect(templatePreviewPage).toContain("AppPageContent");
  expect(templatePreviewPage).toContain("main.overflow-auto");
  expect(templatePreviewPage).toContain("px-[var(--app-page-padding)] py-[1.5rem]");
  expect(templatePreviewPage).toContain("fitToWidth");
  expect(templatePreviewPage).toContain('data-testid="template-detail-content"');
  expect(templatePreviewPage).toContain('data-testid="template-detail-summary-inner"');
  expect(templatePreviewPage).toContain('data-testid="template-detail-paper-viewport"');
  expect(templatePreviewPage).toContain("const documentWrapperRef = React.useRef<HTMLDivElement | null>(null);");
  expect(templatePreviewPage).toContain("const paperViewportRef = React.useRef<HTMLDivElement | null>(null);");
  expect(templatePreviewPage).toContain("const zoomControlsRef = React.useRef<HTMLDivElement | null>(null);");
  expect(templatePreviewPage).toContain("MOBILE_ZOOM_CONTROLS_GAP_PX = 24");
  expect(templatePreviewPage).toContain("style={{ bottom: `${zoomControlsBottomPx}px` }}");
  expect(previewPage).toContain('navigate("/records", { replace: true })');
  expect(templatePreview).toContain('className="w-full animate-slide-up pb-5"');

  expect(meetingPaper).toContain('data-testid="meeting-paper-scale-boundary"');
  expect(meetingPaper).toContain('data-testid="meeting-paper-scale-container"');
  expect(meetingPaper).toContain("documentSeparatorStyle");
  expect(meetingPaper).toContain("renderDocumentSeparator");
  expect(meetingPaper).toContain("companyHeaderCenterText");
  expect(meetingPaper).not.toContain("companyHeaderLeftText");
  expect(meetingPaper).not.toContain("companyHeaderRightText");
  expect(separatorUtils).toContain("dash-dot-dot");
  expect(separatorUtils).toContain("square-dotted");
  expect(meetingEditor).toContain('data-testid="meeting-editor-separator-style-select"');
  expect(meetingEditor).toContain('data-testid="meeting-editor-separator-style-preview"');
  expect(meetingEditor).toContain("companyHeaderCenterText");
  expect(meetingsApi).toContain("companyHeaderCenterText: data.companyHeaderCenterText");
  expect(meetingsApi).toContain("toDocumentSeparatorStyleValue(normalizeDocumentSeparatorStyle(data.documentSeparatorStyle))");
  expect(meetingPaper).toContain('className="relative shrink-0 mx-auto"');
  expect(meetingPaper).toContain('className="absolute inset-x-0 top-0 flex justify-center"');
  expect(meetingPaper).toContain('className="origin-top shrink-0 inline-block"');
  expect(meetingPaper).toContain('contain: "layout paint size"');
});

test("@document-axis-lock detail clamps horizontal movement on wide viewport", async ({ page }) => {
  await page.setViewportSize({ width: 1800, height: 1600 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto(`/meetings/detail/${meetingId}`);
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  await page.evaluate(() => {
    const container = document.querySelector("main.overflow-auto");
    if (!(container instanceof HTMLElement)) {
      throw new Error("missing scroll container");
    }
    container.scrollLeft = 500;
  });

  await page.waitForTimeout(50);

  const state = await readHorizontalState(page);
  expect(state.maxScrollX).toBe(0);
  expect(state.left).toBe(0);
});

test("@document-axis-lock detail applies boundary height at first render without zoom interaction", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1200, height: 1400 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto(`/meetings/detail/${meetingId}`);
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  const initialHeights = await page.evaluate(() => {
    const boundary = document.querySelector('[data-testid="meeting-paper-scale-boundary"]');
    const scaleContainer = document.querySelector(
      '[data-testid="meeting-paper-scale-container"]',
    );
    const firstPage = document.querySelector('[data-testid="meeting-paper-page-1"]');

    if (
      !(boundary instanceof HTMLElement) ||
      !(scaleContainer instanceof HTMLElement) ||
      !(firstPage instanceof HTMLElement)
    ) {
      throw new Error("missing scale boundary nodes");
    }

    const boundaryRect = boundary.getBoundingClientRect();
    const firstPageRect = firstPage.getBoundingClientRect();

    return {
      boundaryHeight: boundaryRect.height,
      firstPageHeight: firstPageRect.height,
      scaleContainerTransform: scaleContainer.style.transform,
    };
  });

  expect(initialHeights.scaleContainerTransform).toContain("scale(");
  expect(initialHeights.boundaryHeight - initialHeights.firstPageHeight).toBeLessThan(2);
});

test("@document-axis-lock detail fits initial page width inside padded viewport", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto(`/meetings/detail/${meetingId}`);
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  const state = await page.evaluate(() => {
    const viewport = document.querySelector('[data-testid="detail-paper-viewport"]');
    const boundary = document.querySelector('[data-testid="meeting-paper-scale-boundary"]');
    const container = document.querySelector("main.overflow-auto");

    if (
      !(viewport instanceof HTMLElement) ||
      !(boundary instanceof HTMLElement) ||
      !(container instanceof HTMLElement)
    ) {
      throw new Error("missing detail fit nodes");
    }

    const viewportRect = viewport.getBoundingClientRect();
    const boundaryRect = boundary.getBoundingClientRect();

    return {
      viewportWidth: viewportRect.width,
      boundaryWidth: boundaryRect.width,
      leftGap: boundaryRect.left - viewportRect.left,
      rightGap: viewportRect.right - boundaryRect.right,
      scrollLeft: container.scrollLeft,
    };
  });

  expect(state.boundaryWidth).toBeLessThanOrEqual(state.viewportWidth + 1);
  expect(Math.abs(state.leftGap - state.rightGap)).toBeLessThanOrEqual(2);
  expect(state.scrollLeft).toBe(0);
});

test("@document-axis-lock detail unlocks horizontal movement on narrow viewport after zoom-in", async ({
  page,
}) => {
  await page.setViewportSize({ width: 740, height: 1200 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto(`/meetings/detail/${meetingId}`);
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  for (let index = 0; index < 6; index += 1) {
    await page.getByLabel("Zoom In").click();
  }
  await page.waitForTimeout(100);

  const leftEdgeState = await page.evaluate(() => {
    const container = document.querySelector("main.overflow-auto");
    const boundary = document.querySelector('[data-testid="meeting-paper-scale-boundary"]');

    if (!(container instanceof HTMLElement) || !(boundary instanceof HTMLElement)) {
      throw new Error("missing nodes");
    }

    const containerRect = container.getBoundingClientRect();
    const boundaryRect = boundary.getBoundingClientRect();

    return {
      boundaryLeft: boundaryRect.left,
      containerLeft: containerRect.left,
    };
  });

  expect(leftEdgeState.boundaryLeft).toBeGreaterThanOrEqual(leftEdgeState.containerLeft - 1);

  const beforeScroll = await readHorizontalState(page);
  expect(beforeScroll.maxScrollX).toBeGreaterThan(0);

  await page.evaluate(() => {
    const container = document.querySelector("main.overflow-auto");
    const boundary = document.querySelector('[data-testid="meeting-paper-scale-boundary"]');

    if (!(container instanceof HTMLElement) || !(boundary instanceof HTMLElement)) {
      throw new Error("missing nodes");
    }

    const maxScrollX = Math.max(
      0,
      Math.ceil(boundary.getBoundingClientRect().width - container.clientWidth),
    );

    container.scrollLeft = maxScrollX;
  });

  await page.waitForTimeout(50);

  const afterScroll = await readHorizontalState(page);
  expect(afterScroll.left).toBeGreaterThan(0);
});

test("@document-axis-lock detail keeps desktop baseline without extra fit-state gap handling", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 1200 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto(`/meetings/detail/${meetingId}`);
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  const state = await readDetailVerticalState(page);

  expect(state.mainScrollHeight).toBeGreaterThan(state.mainClientHeight);
  expect(state.zoomGap).toBeLessThan(0);
});

test("@document-axis-lock detail keeps width threshold baseline without pushing the paper down", async ({
  page,
}) => {
  await seedAuth(page);
  await mockApi(page);
  const states: Record<string, Awaited<ReturnType<typeof readDetailVerticalState>>> = {};

  for (const width of [500, 420, 350]) {
    await page.setViewportSize({ width, height: 812 });
    await page.goto(`/meetings/detail/${meetingId}`);
    await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();
    states[String(width)] = await readDetailVerticalState(page);
  }

  expect(states["500"].wrapperPaddingTop).toBe(0);
  expect(states["420"].wrapperPaddingTop).toBe(0);
  expect(states["350"].wrapperPaddingTop).toBe(0);
  expect(states["500"].boundaryTop).toBeLessThanOrEqual(states["420"].boundaryTop + 8);
  expect(states["420"].boundaryTop).toBeLessThanOrEqual(states["350"].boundaryTop + 8);
});

test("@document-axis-lock detail single-page narrow viewport docks controls near scaled boundary", async ({
  page,
}) => {
  await page.setViewportSize({ width: 350, height: 1000 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto(`/meetings/detail/${meetingId}`);
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  const scaleState = await readDetailScaleLeakState(page);
  const verticalState = await readDetailVerticalState(page);

  expect(scaleState.pageCount).toBe(1);
  expect(verticalState.zoomGap).toBeLessThan(48);
});

test("@document-axis-lock detail multi-page narrow viewport collapses wrapper scrollHeight to scaled boundary", async ({
  page,
}) => {
  await page.setViewportSize({ width: 350, height: 1000 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto(`/meetings/detail/${longMeetingId}`);
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  const state = await readDetailScaleLeakState(page);

  expect(state.pageCount).toBeGreaterThan(1);
  expect(
    Math.abs(
      state.wrapperScrollHeight - (state.boundaryHeight + state.wrapperPaddingBottom),
    ),
  ).toBeLessThan(4);
  expect(
    Math.abs(
      state.mainScrollHeight -
        (
          state.wrapperScrollHeight +
          state.mainPaddingTop +
          state.mainPaddingBottom
        ),
    ),
  ).toBeLessThan(4);
});

test("@document-axis-lock template detail clamps horizontal movement on wide viewport", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1800, height: 1600 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto(`/templates/${templateId}`);
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  await page.evaluate(() => {
    const container = document.querySelector("main.overflow-auto");
    if (!(container instanceof HTMLElement)) {
      throw new Error("missing scroll container");
    }
    container.scrollLeft = 500;
  });

  await page.waitForTimeout(50);

  const state = await readHorizontalState(page);
  expect(state.maxScrollX).toBe(0);
  expect(state.left).toBe(0);
});

test("@document-axis-lock template detail fits initial page width inside padded viewport", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto(`/templates/${templateId}`);
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  const state = await page.evaluate(() => {
    const viewport = document.querySelector('[data-testid="template-detail-paper-viewport"]');
    const boundary = document.querySelector('[data-testid="meeting-paper-scale-boundary"]');
    const container = document.querySelector("main.overflow-auto");

    if (
      !(viewport instanceof HTMLElement) ||
      !(boundary instanceof HTMLElement) ||
      !(container instanceof HTMLElement)
    ) {
      throw new Error("missing template detail fit nodes");
    }

    const viewportRect = viewport.getBoundingClientRect();
    const boundaryRect = boundary.getBoundingClientRect();

    return {
      viewportWidth: viewportRect.width,
      boundaryWidth: boundaryRect.width,
      leftGap: boundaryRect.left - viewportRect.left,
      rightGap: viewportRect.right - boundaryRect.right,
      scrollLeft: container.scrollLeft,
    };
  });

  expect(state.boundaryWidth).toBeLessThanOrEqual(state.viewportWidth + 1);
  expect(Math.abs(state.leftGap - state.rightGap)).toBeLessThanOrEqual(2);
  expect(state.scrollLeft).toBe(0);
});
