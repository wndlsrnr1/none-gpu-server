import { readFileSync } from "node:fs";
import { test, expect, Page, Route } from "@playwright/test";

const meetingId = "layout-contract-1";
const templateId = 401;

const longParagraph = Array.from(
  { length: 140 },
  (_, index) => `장문 요약 문장 ${index + 1}입니다.`,
).join(" ");

const profileEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: {
    id: 9,
    username: "레이아웃 테스터",
    email: "layout@test.dev",
    phoneNumber: "010-1111-2222",
  },
};

const templatesEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: {
    count: 1,
    next: null,
    previous: null,
    results: [
      {
        id: templateId,
        name: "레이아웃 계약 템플릿",
        description: "runtime contract",
        templateContext: "",
        meetingRules: "",
        useMeetingDate: true,
        useAuthor: true,
        useMeetingOverview: true,
        useParticipants: true,
        useSummary: true,
        useMeetingContent: true,
        useDecisions: true,
        useFutureSchedule: true,
        fieldsSchemaJson: [{ name: "추가 논의" }],
        companyHeaderCenterText: "플레이콘 회의 기록 문서",
        documentSeparatorStyle: "DASH_DOT_DOT",
        ordersJson: [
          "summary",
          "meetingcontent",
          "meetingoverview",
          "participants",
          "decisions",
          "futureschedule",
          "추가 논의",
        ],
        createdAt: "2026-02-27T10:00:00.000Z",
        logPosition: "top-left",
      },
    ],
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

const meetingsListEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: {
    count: 1,
    next: null,
    previous: null,
    results: [
      {
        id: Number(meetingId.replace(/\D/g, "") || "1"),
        sessionId: "session-layout-1",
        title: "레이아웃 계약 회의",
        meetingAt: "2026-02-27T09:00:00",
        summary: "요약",
        templateName: "레이아웃 계약 템플릿",
        author: "레이아웃 테스터",
        departmentName: "QA",
        companyHeaderCenterText: "플레이콘 회의 기록 문서",
        documentSeparatorStyle: "DASH_DOT_DOT",
        createdAt: "2026-02-27T10:00:00.000Z",
        updatedAt: "2026-02-27T10:00:00.000Z",
        participants: ["레이아웃 테스터", "개발자"],
      },
    ],
  },
};

const meetingEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: {
    id: meetingId,
    sessionId: "session-layout-1",
    title: "레이아웃 계약 회의",
    meetingAt: "2026-02-27T09:00:00",
    summary: longParagraph,
    meetingOverview: longParagraph,
    meetingContent: longParagraph,
    participants: ["레이아웃 테스터", "  ", "개발자"],
    decisions: ["첫번째 의사결정", "두번째 의사결정"],
    schedules: [
      {
        id: 1,
        name: "후속 작업 1",
        speaker: "레이아웃 테스터",
        assignee: "담당자A",
        dueAt: "2026-03-10",
        originText: "후속 작업을 진행합니다.",
      },
    ],
    templateId,
    templateName: "레이아웃 계약 템플릿",
    departmentName: "QA",
    author: "레이아웃 테스터",
    companyHeaderCenterText: "플레이콘 회의 기록 문서",
    documentSeparatorStyle: "DASH_DOT_DOT",
    sectionOrders: [
      "summary",
      "meetingContent",
      "meetingOverview",
      "participants",
      "decisions",
      "schedules",
      "추가 논의",
    ],
    customFields: {
      "추가 논의": `${longParagraph}\n\n${longParagraph}`,
    },
    logoPosition: "top-left",
    emailRecipients: ["layout@test.dev"],
    createdById: 9,
    createdAt: "2026-02-27T10:00:00.000Z",
  },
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

    if (path.endsWith(`/minutes/${meetingId}`)) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(meetingEnvelope),
      });
      return;
    }

    if (path.endsWith("/minutes")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(meetingsListEnvelope),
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

test.beforeEach(async ({ page }) => {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "test-access-token");
    localStorage.setItem("refreshToken", "test-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "9",
        name: "레이아웃 테스터",
        email: "layout@test.dev",
      }),
    );
  });

  await mockApi(page);
  await page.goto(`/meetings/edit/${meetingId}`);
  await expect(page.getByTestId("meeting-editor-root")).toBeVisible();
});

test("@meeting-edit-layout source contract follows detail design tokens", async () => {
  const editPage = readFileSync(
    new URL("../pages/meetings/MeetingEditPage.tsx", import.meta.url),
    "utf-8",
  );
  const logoSettingsPanel = readFileSync(
    new URL("../pages/meeting/components/logo/MeetingLogoSettingsPanel.tsx", import.meta.url),
    "utf-8",
  );
  const meetingEditor = readFileSync(
    new URL("../pages/meeting/components/MeetingEditor.tsx", import.meta.url),
    "utf-8",
  );
  const meetingsApi = readFileSync(
    new URL("../api/modules/meetings.ts", import.meta.url),
    "utf-8",
  );

  expect(editPage).not.toContain("DocumentViewLayout");
  expect(editPage).toContain("AppPageHeader");
  expect(editPage).toContain("AppPageContent");
  expect(editPage).toContain('title="회의록 수정"');
  expect(editPage).toContain('data-testid="meeting-edit-scroll"');
  expect(editPage).toContain("overflow-auto");
  expect(editPage).toContain("px-[var(--app-page-padding)] py-[1.5rem]");
  expect(editPage).toContain('data-testid="meeting-edit-summary-inner"');
  expect(editPage).toContain('data-testid="meeting-edit-content"');
  expect(editPage).toContain('data-testid="meeting-edit-paper-viewport"');
  expect(editPage).toContain("fitToWidth");
  expect(editPage).toContain("MOBILE_ZOOM_CONTROLS_GAP_PX = 24");
  expect(editPage).toContain("const [zoomControlsBottomPx, setZoomControlsBottomPx] =");
  expect(editPage).toContain("style={{ bottom: `${zoomControlsBottomPx}px` }}");
  expect(editPage).toContain("bg-[#F8FAFC]");
  expect(editPage).toContain("#E3E8EF");
  expect(editPage).toContain("#2B7FFF");
  expect(logoSettingsPanel).toContain('data-testid="meeting-logo-settings-panel"');
  expect(logoSettingsPanel).toContain('data-testid="meeting-logo-upload-box"');
  expect(logoSettingsPanel).toContain("bg-[#FCFCFD]");
  expect(logoSettingsPanel).toContain("border-[#CDD5DF]");
  expect(logoSettingsPanel).toContain("bg-[#EAF2FF]");
  expect(logoSettingsPanel).toContain("border-[#2B7FFF]");
  expect(logoSettingsPanel).toContain("border-[#E3E8EF]");
  expect(logoSettingsPanel).toContain("/assets/templates/check-blue.svg");
  expect(logoSettingsPanel).toContain("h-[6.875rem]");
  expect(logoSettingsPanel).toContain("h-[3.25rem]");
  expect(meetingEditor).toContain("companyHeaderCenterText");
  expect(meetingEditor).not.toContain("companyHeaderLeftText");
  expect(meetingEditor).not.toContain("companyHeaderRightText");
  expect(meetingEditor).toContain('data-testid="meeting-editor-separator-style-select"');
  expect(meetingEditor).toContain('data-testid="meeting-editor-separator-style-preview"');
  expect(meetingEditor).toContain("DOCUMENT_SEPARATOR_STYLE_OPTIONS");
  expect(meetingsApi).toContain("companyHeaderCenterText: data.companyHeaderCenterText");
  expect(meetingsApi).toContain("toDocumentSeparatorStyleValue");
  expect(meetingsApi).toContain("export function normalizeMinutesResponse");
  expect(meetingsApi).toContain("updateMeeting: async (id: string, data: Partial<Meeting>): Promise<Meeting>");
  expect(meetingsApi).toContain("return normalizeMinutesResponse(body);");
  expect(editPage).toContain("queryClient.setQueryData(['meeting', id], savedMeeting);");
  expect(editPage).toContain("await queryClient.invalidateQueries({ queryKey: ['meetings'] });");
});

test("@meeting-edit-layout renders unified summary actions", async ({ page }) => {
  await expect(page.getByRole("heading", { name: "회의록 수정" })).toBeVisible();
  await expect(page.getByTestId("meeting-edit-summary-inner")).toContainText(
    "레이아웃 계약 회의",
  );
  await expect(page.getByTestId("meeting-edit-summary-inner")).toContainText(
    "2026-02-27",
  );
  await expect(page.getByRole("button", { name: "회의록 저장" })).toBeVisible();
  await expect(page.getByRole("button", { name: "회의록 수정 취소" })).toBeVisible();
});

test("@meeting-edit-layout logo settings match template form tokens", async ({
  page,
}) => {
  const panel = page.getByTestId("meeting-logo-settings-panel");
  await expect(panel).toBeVisible();
  await expect(panel).toContainText("로고 설정");
  await expect(panel).toContainText("로고 업로드");
  await expect(panel).toContainText("로고 배치");
  await expect(panel).toContainText("권장 로고 규격: 35 x 12mm");

  await expect(page.getByTestId("meeting-logo-upload-box")).toBeVisible();
  await expect(page.getByRole("button", { name: "파일 선택" })).toBeVisible();
  await expect(page.getByTestId("meeting-logo-position-check-top-left")).toBeVisible();

  await page.getByTestId("meeting-logo-position-bottom-right").click();
  await expect(page.getByTestId("meeting-logo-position-check-bottom-right")).toBeVisible();
});

test("@meeting-edit-layout renders editable center header and separator select", async ({
  page,
}) => {
  await expect(page.getByPlaceholder("문서 중앙 문구를 입력하세요")).toHaveValue(
    "플레이콘 회의 기록 문서",
  );

  const separatorSelect = page.getByTestId("meeting-editor-separator-style-select");
  await expect(separatorSelect).toBeVisible();
  await expect(separatorSelect).toHaveValue("dash-dot-dot");
  await expect(page.getByTestId("meeting-editor-separator-style-preview")).toBeVisible();

  const optionValues = await separatorSelect.locator("option").evaluateAll((options) =>
    options.map((option) => (option as HTMLOptionElement).value),
  );

  expect(optionValues).toEqual([
    "solid",
    "dotted",
    "square-dotted",
    "short-dashed",
    "dashed",
    "long-dashed",
    "dash-dot",
    "dash-dot-dot",
  ]);
});

test("@meeting-edit-layout cancel returns to detail without saving", async ({
  page,
}) => {
  await page.getByRole("button", { name: "회의록 수정 취소" }).click();
  await expect(page).toHaveURL(new RegExp(`/meetings/detail/${meetingId}$`));
});

test("@meeting-edit-layout save keeps mutation flow and returns to detail", async ({
  page,
}) => {
  await page.getByPlaceholder("문서 중앙 문구를 입력하세요").fill("수정 중앙 문구");
  await page
    .getByTestId("meeting-editor-separator-style-select")
    .selectOption("dash-dot-dot");

  const updateRequestPromise = page.waitForRequest((request) => {
    const url = new URL(request.url());
    return (
      request.method() === "PATCH" &&
      url.pathname.endsWith(`/minutes/${meetingId}`)
    );
  });

  page.once("dialog", async (dialog) => {
    expect(dialog.message()).toBe("회의록이 저장되었습니다.");
    await dialog.accept();
  });

  await page.getByRole("button", { name: "회의록 저장" }).click();
  const updateRequest = await updateRequestPromise;
  expect(updateRequest.postDataJSON()).toMatchObject({
    companyHeaderCenterText: "수정 중앙 문구",
    documentSeparatorStyle: "DASH_DOT_DOT",
  });
  await expect(page).toHaveURL(new RegExp(`/meetings/detail/${meetingId}$`));
});

test("@meeting-edit-layout-a4 uses ssot paddings in paged frame content", async ({
  page,
}) => {
  const pageContent = page.getByTestId("meeting-editor-page-1-content");
  await expect(pageContent).toBeVisible();

  const style = (await pageContent.getAttribute("style")) || "";
  expect(style).toContain("padding: 28mm 22mm");
});

test("@meeting-edit-layout-continuity renders continuation chunks without continuation label", async ({
  page,
}) => {
  const pages = page.locator('[data-testid^="meeting-editor-page-"]');
  await expect(pages.first()).toBeVisible();

  const pageCount = await pages.count();
  expect(pageCount).toBeGreaterThan(1);

  await expect(page.locator("text=주요 요약").first()).toBeVisible();
  await expect(page.locator("text=(계속)")).toHaveCount(0);
});

test("@meeting-edit-layout-axis-lock zoom-in unlock keeps content centerable", async ({
  page,
}) => {
  await page.setViewportSize({ width: 820, height: 1200 });

  const container = page.getByTestId("meeting-edit-scroll");
  await expect(container).toBeVisible();

  await expect(page.getByLabel("Zoom In")).toBeVisible();
  for (let clickCount = 0; clickCount < 8; clickCount += 1) {
    await page.getByLabel("Zoom In").click();
  }
  await page.waitForTimeout(100);

  const afterZoom = await page.evaluate(() => {
    const containerNode = document.querySelector('[data-testid="meeting-edit-scroll"]');
    const viewportNode = document.querySelector('[data-testid="meeting-edit-paper-viewport"]');
    const contentNode = document.querySelector('[data-testid="meeting-editor-scale-container"]');

    if (!(containerNode instanceof HTMLElement)) {
      throw new Error("missing meeting-edit-scroll");
    }

    if (!(viewportNode instanceof HTMLElement)) {
      throw new Error("missing meeting-edit-paper-viewport");
    }

    if (!(contentNode instanceof HTMLElement)) {
      throw new Error("missing scaled editor root");
    }

    const maxScrollX = Math.max(
      0,
      Math.ceil(contentNode.getBoundingClientRect().width - viewportNode.clientWidth),
    );

    return {
      scrollLeft: containerNode.scrollLeft,
      maxScrollX,
    };
  });

  expect(afterZoom.maxScrollX).toBeGreaterThan(0);
  expect(afterZoom.scrollLeft).toBeGreaterThanOrEqual(0);
});

test("@meeting-edit-layout mobile fit keeps editor inside padded viewport", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });

  const viewport = page.getByTestId("meeting-edit-paper-viewport");
  const scaleContainer = page.getByTestId("meeting-editor-scale-container");
  await expect(viewport).toBeVisible();
  await expect(scaleContainer).toBeVisible();

  await page.waitForFunction(() => {
    const viewportNode = document.querySelector('[data-testid="meeting-edit-paper-viewport"]');
    const scaleNode = document.querySelector('[data-testid="meeting-editor-scale-container"]');

    if (!(viewportNode instanceof HTMLElement) || !(scaleNode instanceof HTMLElement)) {
      return false;
    }

    const viewportRect = viewportNode.getBoundingClientRect();
    const scaleRect = scaleNode.getBoundingClientRect();
    return scaleRect.width > 0 && scaleRect.width <= viewportRect.width + 1;
  });
});
