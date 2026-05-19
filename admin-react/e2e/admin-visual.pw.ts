import { expect, test, type Page, type Route } from "@playwright/test";
import { mkdirSync } from "node:fs";
import path from "node:path";

interface ApiRequestRecord {
  method: string;
  url: string;
  body: unknown;
}

interface ActionColumnScreen {
  headingName: string;
  navName: string;
  rowName: RegExp;
}

interface VisualAdminUser {
  id: number;
  email: string;
  username: string;
  type: "ADMIN" | "USER";
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

interface TextBoundingBox {
  text: string;
  left: number;
  right: number;
  top: number;
  bottom: number;
  width: number;
  height: number;
}

async function fulfillJson(route: Route, body: unknown, status: number = 200): Promise<void> {
  await route.fulfill({
    status,
    contentType: "application/json",
    body: JSON.stringify(body)
  });
}

async function login(page: Page): Promise<void> {
  await page.route("**/api/v1/auth/login", async (route: Route): Promise<void> => {
    await fulfillJson(route, { accessToken: "admin-access-token", refreshToken: "admin-refresh-token" });
  });
  await page.route("**/api/v1/users/me/profile", async (route: Route): Promise<void> => {
    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: { id: 1, email: "admin@example.com", username: "관리자", type: "ADMIN", isActive: true }
    });
  });
  await installDashboardOverviewMocks(page);
  await page.goto("/login");
  await page.getByLabel("관리자 이메일").fill("admin@example.com");
  await page.getByLabel("비밀번호").fill("password123");
  await page.getByRole("button", { name: "관리자 로그인" }).click();
  await expect(page.getByRole("heading", { name: "관리자 대시보드" })).toBeVisible();
}

async function installDashboardOverviewMocks(page: Page): Promise<void> {
  await page.route("**/api/v1/admin/orders/overview", async (route: Route): Promise<void> => {
    await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleOrderOverview() });
  });
  await page.route("**/api/v1/admin/users/overview", async (route: Route): Promise<void> => {
    await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleUserOverview() });
  });
  await page.route("**/api/v1/admin/support-inquiries/overview", async (route: Route): Promise<void> => {
    await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleSupportOverview() });
  });
  await page.route("**/api/v1/admin/minutes/overview", async (route: Route): Promise<void> => {
    await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleMinutesOverview() });
  });
  await page.route("**/api/v1/admin/credits/overview", async (route: Route): Promise<void> => {
    await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleCreditOverview() });
  });
}

function sampleOrderOverview(): Record<string, unknown> {
  return {
    generatedAt: "2026-05-12T12:15:00",
    today: { orderCount: 3, paidRevenue: 30000 },
    trends: createThirtyDayDateRange().map((date: string, index: number): Record<string, unknown> => ({
      date,
      orderCount: index === 15 ? 1 : 0,
      paidRevenue: index === 15 ? 30000 : 0,
      failedOrCancelledCount: 0
    })),
    failedOrders: [],
    recentOrders: []
  };
}

function sampleUserOverview(): Record<string, unknown> {
  return {
    generatedAt: "2026-05-12T12:15:00",
    newUserCount: 3,
    suspendedUserCount: 0,
    trends: createThirtyDayDateRange().map((date: string, index: number): Record<string, unknown> => ({
      date,
      newUserCount: index === 5 ? 1 : index === 15 ? 3 : 0
    }))
  };
}

function sampleZeroUserOverview(): Record<string, unknown> {
  return {
    generatedAt: "2026-05-12T12:15:00",
    newUserCount: 0,
    suspendedUserCount: 0,
    trends: createThirtyDayDateRange().map((date: string): Record<string, unknown> => ({
      date,
      newUserCount: 0
    }))
  };
}

function createThirtyDayDateRange(): Array<string> {
  return Array.from({ length: 30 }, (_: unknown, index: number): string => {
    const day: number = 14 + index;
    const month: string = day > 30 ? "05" : "04";
    const dayOfMonth: number = day > 30 ? day - 30 : day;

    return `2026-${month}-${String(dayOfMonth).padStart(2, "0")}`;
  });
}

function sampleSupportOverview(): Record<string, unknown> {
  return { generatedAt: "2026-05-12T12:15:00", pendingInquiryCount: 0, trends: [], pendingInquiries: [], recentInquiries: [] };
}

function sampleMinutesOverview(): Record<string, unknown> {
  return { generatedAt: "2026-05-12T12:15:00", failedProcessingCount: 0, activeVendorCount: 0, totalVendorCount: 0, trends: [], failedProcessingJobs: [], vendorAlerts: [] };
}

function sampleCreditOverview(): Record<string, unknown> {
  return { generatedAt: "2026-05-12T12:15:00", lowCreditWalletCount: 0, storageExpiringWalletCount: 0, trends: [], walletAlerts: [] };
}

async function assertNoDocumentOverflow(page: Page): Promise<void> {
  const overflow = await page.evaluate((): number => (
    document.documentElement.scrollWidth - window.innerWidth
  ));
  expect(overflow).toBeLessThanOrEqual(2);
}

async function assertSidebarFixedToLeft(page: Page): Promise<void> {
  const sidebarBox = await page.locator(".admin-sidebar").boundingBox();
  const viewportHeight = page.viewportSize()?.height ?? 0;

  expect(sidebarBox).not.toBeNull();
  expect(sidebarBox?.x).toBeLessThanOrEqual(1);
  expect(sidebarBox?.y).toBeLessThanOrEqual(1);
  expect(Math.abs((sidebarBox?.height ?? 0) - viewportHeight)).toBeLessThanOrEqual(2);
}

async function assertAdminMainOwnsVerticalScroll(page: Page): Promise<void> {
  const main = page.locator(".admin-main");
  const viewportHeight = page.viewportSize()?.height ?? 0;
  const mainBox = await main.boundingBox();
  const documentOverflowHeight = await page.evaluate((): number => (
    document.documentElement.scrollHeight - window.innerHeight
  ));
  const scrollResult = await main.evaluate((element: HTMLElement): number => {
    element.scrollTop = 520;

    return element.scrollTop;
  });
  const windowScrollY = await page.evaluate((): number => window.scrollY);

  expect(mainBox).not.toBeNull();
  expect(Math.abs((mainBox?.height ?? 0) - viewportHeight)).toBeLessThanOrEqual(2);
  expect(documentOverflowHeight).toBeLessThanOrEqual(2);
  expect(scrollResult).toBeGreaterThan(80);
  expect(windowScrollY).toBe(0);
}

async function assertDashboardTrendCardsHaveEqualHeight(page: Page): Promise<void> {
  const orderCardBox = await page.getByTestId("admin-trend-chart-order-revenue").boundingBox();
  const userCardBox = await page.getByTestId("admin-trend-chart-user-growth").boundingBox();

  expect(orderCardBox).not.toBeNull();
  expect(userCardBox).not.toBeNull();
  expect(Math.abs((orderCardBox?.height ?? 0) - (userCardBox?.height ?? 0))).toBeLessThanOrEqual(2);
}

async function assertUserGrowthChartScale(page: Page): Promise<void> {
  const userChart = page.getByTestId("admin-trend-chart-user-growth");
  const chartSvgBox = await userChart.locator(".recharts-surface").boundingBox();
  const yTicks = await userChart.getByTestId("admin-trend-chart-y-tick").allTextContents();

  await expect(userChart.locator(".recharts-cartesian-grid")).toBeVisible();
  expect(chartSvgBox).not.toBeNull();
  expect(chartSvgBox?.width).toBeGreaterThan(320);
  expect(yTicks).toContain("3");
  expect(yTicks[yTicks.length - 1]).toBe("3");
}

async function assertZeroUserGrowthChartFallback(page: Page): Promise<void> {
  const userChart = page.getByTestId("admin-trend-chart-user-growth");
  const chartSvgBox = await userChart.locator(".recharts-surface").boundingBox();
  const yTicks = await userChart.getByTestId("admin-trend-chart-y-tick").allTextContents();

  expect(chartSvgBox).not.toBeNull();
  expect(chartSvgBox?.width).toBeGreaterThan(320);
  expect(yTicks[yTicks.length - 1]).toBe("1");
}

async function collectVisibleTextBoundingBoxes(page: Page, chartTestId: string, selector: string): Promise<Array<TextBoundingBox>> {
  return page.getByTestId(chartTestId).locator(selector).evaluateAll((elements: Array<Element>): Array<TextBoundingBox> => (
    elements
      .map((element: Element): TextBoundingBox => {
        const rect: DOMRect = element.getBoundingClientRect();

        return {
          text: element.textContent?.trim() ?? "",
          left: rect.left,
          right: rect.right,
          top: rect.top,
          bottom: rect.bottom,
          width: rect.width,
          height: rect.height
        };
      })
      .filter((rect: TextBoundingBox): boolean => rect.text.length > 0 && rect.width > 0 && rect.height > 0)
  ));
}

async function assertThirtyDayDateTicksAvoidFinalDayCollision(page: Page, chartTestId: string): Promise<void> {
  const boxes: Array<TextBoundingBox> = await collectVisibleTextBoundingBoxes(
    page,
    chartTestId,
    ".recharts-surface text"
  );
  const labels: Array<string> = boxes
    .map((box: TextBoundingBox): string => box.text)
    .filter((text: string): boolean => /^\d{2}\.\d{2}$/.test(text));

  expect(labels).toEqual(["04.14", "04.21", "04.28", "05.05", "05.13"]);
}

async function assertDateTicksDoNotOverlap(page: Page, chartTestId: string): Promise<void> {
  const dateBoxes: Array<TextBoundingBox> = (
    await collectVisibleTextBoundingBoxes(page, chartTestId, ".recharts-surface text")
  )
    .filter((box: TextBoundingBox): boolean => /^\d{2}\.\d{2}$/.test(box.text));
  const sortedBoxes: Array<TextBoundingBox> = [...dateBoxes].sort((current: TextBoundingBox, next: TextBoundingBox): number => current.left - next.left);

  for (let index = 1; index < sortedBoxes.length; index += 1) {
    const previous: TextBoundingBox = sortedBoxes[index - 1];
    const current: TextBoundingBox = sortedBoxes[index];

    expect(current.left, `${previous.text} overlaps ${current.text}`).toBeGreaterThanOrEqual(previous.right - 1);
  }
}

async function assertPointLabelsHiddenWhenIdle(page: Page, chartTestId: string): Promise<void> {
  await expect(page.getByTestId(chartTestId).getByTestId("admin-trend-chart-point-label")).toHaveCount(0);
}

async function assertUserGrowthTooltipUsesAppTokens(page: Page): Promise<void> {
  const userChart = page.getByTestId("admin-trend-chart-user-growth");
  const peakDotBox = await userChart.locator(".recharts-line-dot").nth(15).boundingBox();

  expect(peakDotBox).not.toBeNull();
  await page.mouse.move((peakDotBox?.x ?? 0) + (peakDotBox?.width ?? 0) / 2, (peakDotBox?.y ?? 0) + (peakDotBox?.height ?? 0) / 2);

  const tooltip = userChart.locator(".dashboard-chart-tooltip");
  await expect(tooltip).toBeVisible();
  await expect(tooltip).toContainText("value : 3명");
  await expect(tooltip).toHaveCSS("background-color", "rgb(255, 255, 255)");
}

function createVisualAdminUsers(): Array<VisualAdminUser> {
  const users: Array<Omit<VisualAdminUser, "createdAt" | "updatedAt">> = [
    { id: 1, email: "active@example.com", username: "활성 사용자", type: "USER", isActive: true },
    { id: 2, email: "suspended@example.com", username: "정지 사용자", type: "USER", isActive: false },
    { id: 3, email: "admin-user@example.com", username: "관리자 사용자", type: "ADMIN", isActive: true },
    { id: 4, email: "finance@example.com", username: "재무 담당자", type: "USER", isActive: true },
    { id: 5, email: "support@example.com", username: "지원 담당자", type: "USER", isActive: true },
    { id: 6, email: "sales@example.com", username: "영업 담당자", type: "USER", isActive: true },
    { id: 7, email: "rnIwhd0203@naver.com", username: "길귀중", type: "USER", isActive: false },
    { id: 8, email: "user.one@example.com", username: "주인국", type: "USER", isActive: true },
    { id: 9, email: "user@example.com", username: "홍갈동", type: "USER", isActive: true },
    { id: 10, email: "podoinc@naver.com", username: "User", type: "USER", isActive: true },
    { id: 11, email: "user.two@example.com", username: "User", type: "USER", isActive: true },
    { id: 12, email: "ops@example.com", username: "운영 담당자", type: "ADMIN", isActive: true },
    { id: 13, email: "daniel@safeware.co.kr", username: "User", type: "USER", isActive: false }
  ];

  return users.map((user: Omit<VisualAdminUser, "createdAt" | "updatedAt">): VisualAdminUser => ({
    ...user,
    createdAt: "2026-05-11T06:20:00",
    updatedAt: "2026-05-11T06:30:00"
  }));
}


async function dragScrollArea(page: Page, areaIndex: number): Promise<number> {
  const area = page.locator(".table-scroll").nth(areaIndex);
  const box = await area.boundingBox();
  expect(box).not.toBeNull();

  const startX = (box?.x ?? 0) + Math.min((box?.width ?? 0) - 28, 320);
  const y = (box?.y ?? 0) + Math.min((box?.height ?? 0) - 24, 84);
  await page.mouse.move(startX, y);
  await page.mouse.down();
  await page.mouse.move(startX - 260, y, { steps: 12 });
  await page.mouse.up();

  return area.evaluate((element: HTMLElement): number => element.scrollLeft);
}

async function assertActionColumnAligned(page: Page, rowName: RegExp): Promise<void> {
  const table = page.locator(".table-scroll").first();
  const actionHeader = table.getByRole("columnheader", { name: "작업" });
  const actionColumnIndex = await actionHeader.evaluate((element: HTMLElement): number => {
    const headerRow = element.closest("tr");

    if (!headerRow) {
      return -1;
    }

    return Array.from(headerRow.children).indexOf(element);
  });
  const headerBox = await actionHeader.boundingBox();
  const actionCellBox = await table.getByRole("row", { name: rowName }).locator("td").nth(actionColumnIndex).boundingBox();

  expect(actionColumnIndex).toBeGreaterThanOrEqual(0);
  expect(headerBox).not.toBeNull();
  expect(actionCellBox).not.toBeNull();
  expect(Math.abs((headerBox?.x ?? 0) - (actionCellBox?.x ?? 0))).toBeLessThanOrEqual(2);
  expect(Math.abs((headerBox?.width ?? 0) - (actionCellBox?.width ?? 0))).toBeLessThanOrEqual(2);
}

async function assertTableCellsCenterAligned(page: Page): Promise<void> {
  const table = page.locator(".table-scroll").first();

  await expect(table.locator("thead th").first()).toHaveCSS("text-align", "center");
  await expect(table.locator("tbody td").first()).toHaveCSS("text-align", "center");
}

test("관리자 주요 화면은 데스크톱과 모바일 스크린샷에서 문서 가로 overflow가 없다", async ({ page }, testInfo): Promise<void> => {
  const screenshotDir = path.join(testInfo.project.outputDir, "admin-screenshots");
  mkdirSync(screenshotDir, { recursive: true });

  await installVisualMocks(page);
  await page.setViewportSize({ width: 1440, height: 980 });
  await login(page);

  await page.getByRole("link", { name: "벤더 설정" }).click();
  await expect(page.getByRole("heading", { name: "벤더 설정 관리" })).toBeVisible();
  await assertNoDocumentOverflow(page);
  await page.screenshot({ path: path.join(screenshotDir, "vendors-desktop.png"), fullPage: true });

  await page.getByRole("link", { name: "공지 관리" }).click();
  await expect(page.getByRole("heading", { name: "공지 관리" })).toBeVisible();
  await assertNoDocumentOverflow(page);
  await page.screenshot({ path: path.join(screenshotDir, "notices-desktop.png"), fullPage: true });

  await page.getByRole("tab", { name: "카테고리" }).click();
  await expect(page.getByRole("heading", { name: "공지 카테고리" })).toBeVisible();
  await assertNoDocumentOverflow(page);
  await page.screenshot({ path: path.join(screenshotDir, "notice-categories-desktop.png"), fullPage: true });

  await page.setViewportSize({ width: 390, height: 920 });
  await page.getByRole("link", { name: "벤더 설정" }).click();
  await expect(page.getByRole("heading", { name: "벤더 설정 관리" })).toBeVisible();
  await assertNoDocumentOverflow(page);
  await page.screenshot({ path: path.join(screenshotDir, "vendors-mobile.png"), fullPage: true });
});

test("관리자 대시보드 추이 그래프는 기본 포인트 숫자를 숨기고 hover tooltip과 최대값 기준 Y축을 표시한다", async ({ page }): Promise<void> => {
  await installVisualMocks(page);
  await page.setViewportSize({ width: 1440, height: 980 });
  await login(page);

  await assertUserGrowthChartScale(page);
  await assertPointLabelsHiddenWhenIdle(page, "admin-trend-chart-user-growth");
  await assertThirtyDayDateTicksAvoidFinalDayCollision(page, "admin-trend-chart-user-growth");
  await assertDateTicksDoNotOverlap(page, "admin-trend-chart-user-growth");
  await assertUserGrowthTooltipUsesAppTokens(page);
  await assertDashboardTrendCardsHaveEqualHeight(page);
  await assertNoDocumentOverflow(page);

  await page.setViewportSize({ width: 390, height: 920 });
  await assertPointLabelsHiddenWhenIdle(page, "admin-trend-chart-user-growth");
  await assertNoDocumentOverflow(page);
});

test("사용자 증가 추이가 모두 0이면 Y축 최상단을 1로 표시한다", async ({ page }): Promise<void> => {
  await installVisualMocks(page);
  await page.setViewportSize({ width: 1440, height: 980 });
  await login(page);
  await page.route("**/api/v1/admin/users/overview", async (route: Route): Promise<void> => {
    await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleZeroUserOverview() });
  });
  await page.reload();
  await expect(page.getByRole("heading", { name: "관리자 대시보드" })).toBeVisible();

  await assertZeroUserGrowthChartFallback(page);
  await assertPointLabelsHiddenWhenIdle(page, "admin-trend-chart-user-growth");
});

test("관리자 레이아웃은 모바일에서도 왼쪽 탭을 고정하고 표 카드별로만 드래그 스크롤한다", async ({ page }): Promise<void> => {
  await installVisualMocks(page);
  await page.setViewportSize({ width: 390, height: 920 });
  await login(page);

  await assertSidebarFixedToLeft(page);
  await assertNoDocumentOverflow(page);

  await page.getByRole("link", { name: "크레딧 관리" }).click();
  await expect(page.getByRole("heading", { name: "크레딧 관리" })).toBeVisible();
  const creditAccountRow = page.getByRole("row", { name: /user@example\.com/ });
  await expect(creditAccountRow.getByRole("button", { name: "로그 조회" })).toHaveCount(0);
  await creditAccountRow.click();
  await expect(page.locator(".table-scroll")).toHaveCount(2);

  const firstScrollLeft = await dragScrollArea(page, 0);
  const secondScrollLeftAfterFirstDrag = await page.locator(".table-scroll").nth(1).evaluate((element: HTMLElement): number => element.scrollLeft);
  expect(firstScrollLeft).toBeGreaterThan(80);
  expect(secondScrollLeftAfterFirstDrag).toBe(0);

  const secondScrollLeft = await dragScrollArea(page, 1);
  const firstScrollLeftAfterSecondDrag = await page.locator(".table-scroll").nth(0).evaluate((element: HTMLElement): number => element.scrollLeft);
  expect(secondScrollLeft).toBeGreaterThan(80);
  expect(firstScrollLeftAfterSecondDrag).toBe(firstScrollLeft);
  await assertNoDocumentOverflow(page);

  await page.getByRole("link", { name: "사용자 관리" }).click();
  await expect(page.getByRole("heading", { name: "사용자 목록" })).toBeVisible();
  await assertAdminMainOwnsVerticalScroll(page);
});

test("관리자 표 작업 컬럼은 헤더와 본문 셀 경계를 공유한다", async ({ page }): Promise<void> => {
  const screens: Array<ActionColumnScreen> = [
    { navName: "주문 관리", headingName: "주문 목록", rowName: /visual-order@example\.com/ },
    { navName: "상품 관리", headingName: "상품 목록", rowName: /시각 회귀 상품/ },
    { navName: "크레딧 관리", headingName: "크레딧 관리", rowName: /user@example\.com/ },
    { navName: "사용자 관리", headingName: "사용자 목록", rowName: /active@example\.com/ },
    { navName: "공지 관리", headingName: "공지 관리", rowName: /서비스 점검 안내/ },
    { navName: "벤더 설정", headingName: "벤더 설정 관리", rowName: /google/ }
  ];

  await installVisualMocks(page);
  await page.setViewportSize({ width: 1440, height: 980 });
  await login(page);

  for (const screen of screens) {
    await page.getByRole("link", { name: screen.navName }).click();
    await expect(page.getByRole("heading", { name: screen.headingName })).toBeVisible();
    await assertTableCellsCenterAligned(page);
    await assertActionColumnAligned(page, screen.rowName);
    await assertNoDocumentOverflow(page);
  }

  await page.getByRole("link", { name: "공지 관리" }).click();
  await page.getByRole("tab", { name: "카테고리" }).click();
  await expect(page.getByRole("heading", { name: "공지 카테고리" })).toBeVisible();
  await assertTableCellsCenterAligned(page);
  await assertActionColumnAligned(page, /maintenance/);
  await assertNoDocumentOverflow(page);
});

async function installVisualMocks(page: Page): Promise<void> {
  const requests: Array<ApiRequestRecord> = [];

  await page.route("**/api/v1/admin/orders**", async (route: Route): Promise<void> => {
    requests.push({ method: route.request().method(), url: route.request().url(), body: null });
    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: {
        count: 1,
        next: null,
        previous: null,
        results: [{
          id: 101,
          userId: 21,
          userEmail: "visual-order@example.com",
          username: "시각 주문자",
          totalPrice: 10000,
          status: "PENDING",
          createdAt: "2026-05-01T10:00:00",
          updatedAt: "2026-05-02T10:00:00",
          orderItems: [{ id: 501, productId: 11, productName: "시각 회귀 상품", quantity: 1, price: 10000 }]
        }]
      }
    });
  });

  await page.route("**/api/v1/admin/products**", async (route: Route): Promise<void> => {
    requests.push({ method: route.request().method(), url: route.request().url(), body: null });
    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: {
        count: 1,
        next: null,
        previous: null,
        results: [{
          id: 11,
          name: "시각 회귀 상품",
          amount: 100,
          price: 10000,
          resourceType: "CREDIT",
          createdAt: "2026-05-01T10:00:00",
          updatedAt: "2026-05-02T10:00:00"
        }]
      }
    });
  });

  await page.route("**/api/v1/admin/minutes/vendors**", async (route: Route): Promise<void> => {
    requests.push({ method: route.request().method(), url: route.request().url(), body: null });
    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: [{
        id: 31,
        vendorName: "google",
        configAlias: "google-ai-studio-3-1",
        baseUrl: "https://generativelanguage.googleapis.com/v1beta/models/",
        apiKey: "AI-secret-key",
        adminKey: "secret-admin-key",
        projectId: "meeting-flow",
        organizationId: "example-org",
        modelName: "gemini-3.1-pro-preview",
        config: { temperature: 0.2 },
        isActive: true,
        createdAt: "2026-04-23T06:30:00",
        updatedAt: "2026-04-23T06:30:00"
      }]
    });
  });

  await page.route("**/api/v1/admin/notices**", async (route: Route): Promise<void> => {
    requests.push({ method: route.request().method(), url: route.request().url(), body: null });
    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: {
        count: 1,
        next: null,
        previous: null,
        results: [{
          id: "maintenance",
          title: "서비스 점검 안내",
          summary: "정기 점검 안내입니다.",
          content: ["점검 시간: 02:00"],
          category: "maintenance",
          categoryId: 7,
          categoryLabel: "운영",
          audience: "ALL",
          isPinned: true,
          isNew: true,
          publishedAt: "2026-05-01T10:00:00",
          createdAt: "2026-05-01T10:00:00",
          updatedAt: "2026-05-02T10:00:00"
        }]
      }
    });
  });

  await page.route("**/api/v1/admin/notice-categories**", async (route: Route): Promise<void> => {
    requests.push({ method: route.request().method(), url: route.request().url(), body: null });
    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: {
        count: 1,
        next: null,
        previous: null,
        results: [{
          id: 7,
          code: "maintenance",
          label: "운영",
          displayOrder: 10,
          isActive: true,
          createdAt: "2026-05-01T10:00:00",
          updatedAt: "2026-05-02T10:00:00"
        }]
      }
    });
  });

  await page.route("**/api/v1/admin/support-inquiries**", async (route: Route): Promise<void> => {
    requests.push({ method: route.request().method(), url: route.request().url(), body: null });
    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: {
        count: 1,
        next: null,
        previous: null,
        results: [{
          id: 701,
          userId: 21,
          userEmail: "support@example.com",
          title: "레이아웃 문의",
          content: "표 레이아웃 확인 요청",
          createdAt: "2026-05-03T10:00:00",
          status: "PENDING",
          answer: null,
          answeredByUserId: null,
          answeredAt: null
        }]
      }
    });
  });

  await page.route("**/api/v1/admin/credits/users**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: null });

    if (new URL(request.url()).pathname.endsWith("/logs")) {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: {
          count: 1,
          next: null,
          previous: null,
          results: [{
            id: 901,
            transactionType: "ADMIN_CREDIT",
            resourceType: "CREDIT",
            amount: 300,
            orderId: null,
            description: "운영 보정",
            createdAt: "2026-05-02T10:00:00"
          }]
        }
      });
      return;
    }

    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: {
        count: 1,
        next: null,
        previous: null,
        results: [{
          userId: 21,
          email: "user@example.com",
          username: "user",
          companyId: 100,
          companyName: "a3470d19-1fea-4301-be57-717178b51626",
          creditBalance: 254,
          storageBytes: 0,
          storageExpiresAt: null,
          walletUpdatedAt: "2026-04-24T04:20:00"
        }]
      }
    });
  });

  await page.route("**/api/v1/admin/users**", async (route: Route): Promise<void> => {
    requests.push({ method: route.request().method(), url: route.request().url(), body: null });
    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: {
        count: 13,
        next: null,
        previous: null,
        results: createVisualAdminUsers()
      }
    });
  });
}
