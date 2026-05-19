import { expect, test, type Page, type Route } from "@playwright/test";

interface ApiRequestRecord {
  method: string;
  url: string;
  body: unknown;
}

function parseRequestBody(route: Route): unknown {
  const rawBody = route.request().postData();
  return rawBody ? JSON.parse(rawBody) as unknown : null;
}

async function fulfillJson(route: Route, body: unknown, status: number = 200): Promise<void> {
  await route.fulfill({
    status,
    contentType: "application/json",
    body: JSON.stringify(body)
  });
}

async function installAuthMocks(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
  await page.route("**/api/v1/auth/login", async (route: Route): Promise<void> => {
    requests.push({ method: route.request().method(), url: route.request().url(), body: parseRequestBody(route) });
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
}

async function login(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
  await installAuthMocks(page, requests);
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
  return { generatedAt: "2026-05-12T12:15:00", today: { orderCount: 0, paidRevenue: 0 }, trends: [], failedOrders: [], recentOrders: [] };
}

function sampleUserOverview(): Record<string, unknown> {
  return { generatedAt: "2026-05-12T12:15:00", newUserCount: 0, suspendedUserCount: 0, trends: [] };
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

test("공지 관리 화면은 생성과 삭제에 필요한 관리자 API payload를 보낸다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installNoticeMocks(page, requests);
  await installNoticeCategoryMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "공지 관리" }).click();
  await expect(page.getByRole("heading", { name: "공지 관리" })).toBeVisible();
  await expect(page.getByText("서비스 점검 안내")).toBeVisible();

  await page.getByRole("link", { name: "공지 생성" }).click();
  await expect(page.getByLabel("공지 ID")).toHaveCount(0);
  await page.getByLabel("제목").fill("5월 서비스 점검 안내");
  await page.getByLabel("요약").fill("시스템 안정화를 위한 점검입니다.");
  await page.getByLabel("본문").fill("점검 시간: 02:00\n영향 범위: 회의록 생성");
  await page.getByLabel("카테고리").selectOption("7");
  await page.getByLabel("대상").selectOption("ALL");
  await page.getByLabel("상단 고정").check();
  await page.getByRole("button", { name: "공지 저장" }).click();

  await page.getByRole("link", { name: "공지 관리" }).click();
  await expect(page.getByRole("heading", { name: "공지 관리" })).toBeVisible();
  await page.getByRole("button", { name: "삭제" }).click();
  await expect(page.getByRole("dialog", { name: "공지 삭제 확인" })).toBeVisible();
  await page.getByRole("button", { name: "삭제 확정" }).click();

  const createNoticeRequest = requests.find((request: ApiRequestRecord): boolean => (
    request.method === "POST" && request.url.includes("/api/v1/admin/notices")
  ));

  expect(createNoticeRequest?.body).not.toHaveProperty("id");
  expect(requests).toContainEqual(expect.objectContaining({
    method: "POST",
    url: expect.stringContaining("/api/v1/admin/notices"),
    body: expect.objectContaining({
      title: "5월 서비스 점검 안내",
      content: ["점검 시간: 02:00", "영향 범위: 회의록 생성"],
      categoryId: 7,
      category: "maintenance",
      audience: "ALL",
      isPinned: true
    })
  }));
  expect(requests).toContainEqual(expect.objectContaining({
    method: "DELETE",
    url: expect.stringContaining("/api/v1/admin/notices/maintenance")
  }));
});

test("공지 목록 row는 상세로 이동하고 수정 삭제 액션은 독립 동작한다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installNoticeMocks(page, requests);
  await installNoticeCategoryMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "공지 관리" }).click();
  await expect(page.getByRole("heading", { name: "공지 관리" })).toBeVisible();
  const noticeRow = page.getByRole("row", { name: /서비스 점검 안내/ });
  await expect(noticeRow.getByRole("link", { name: "상세" })).toHaveCount(0);

  await noticeRow.click();
  await expect(page.getByRole("heading", { name: "공지 상세" })).toBeVisible();

  await page.getByRole("link", { name: "목록으로" }).click();
  await page.getByRole("row", { name: /서비스 점검 안내/ }).getByRole("link", { name: "수정" }).click();
  await expect(page.getByRole("heading", { name: "공지 수정" })).toBeVisible();

  await page.getByRole("link", { name: "공지 관리" }).click();
  await page.getByRole("row", { name: /서비스 점검 안내/ }).getByRole("button", { name: "삭제" }).click();
  await expect(page.getByRole("dialog", { name: "공지 삭제 확인" })).toBeVisible();
});

test("공지 관리 카테고리 탭은 생성 수정 삭제 payload를 보낸다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installNoticeMocks(page, requests);
  await installNoticeCategoryMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "공지 관리" }).click();
  await page.getByRole("tab", { name: "카테고리" }).click();
  await expect(page.getByRole("heading", { name: "공지 카테고리" })).toBeVisible();
  await expect(page.getByPlaceholder("코드 또는 이름")).toBeVisible();
  await expect(page.getByRole("columnheader", { name: "이름" })).toBeVisible();
  await page.getByRole("button", { name: "카테고리 생성" }).click();
  await page.getByLabel("코드").fill("release");
  await expect(page.getByText("영문 식별자입니다. 예: RELEASE, EVENT. 생성 후 변경되지 않습니다.")).toBeVisible();
  await page.getByLabel("이름").fill("릴리즈");
  await expect(page.getByLabel("표시 순서")).toHaveCount(0);
  await page.getByRole("checkbox", { name: "활성" }).check();
  await page.getByRole("button", { name: "카테고리 저장" }).click();

  await page.getByRole("button", { name: "수정" }).first().click();
  await page.getByLabel("이름").fill("운영 공지");
  await page.getByRole("button", { name: "카테고리 저장" }).click();

  await page.getByRole("button", { name: "아래로" }).first().click();

  await page.getByRole("button", { name: "삭제" }).first().click();
  await expect(page.getByRole("dialog", { name: "공지 카테고리 삭제 확인" })).toBeVisible();
  await page.getByRole("button", { name: "삭제 확정" }).click();

  expect(requests).toContainEqual(expect.objectContaining({
    method: "POST",
    body: { code: "release", label: "릴리즈", isActive: true }
  }));
  expect(requests).toContainEqual(expect.objectContaining({
    method: "PUT",
    url: expect.stringContaining("/api/v1/admin/notice-categories/7"),
    body: { label: "운영 공지", isActive: true }
  }));
  expect(requests).toContainEqual(expect.objectContaining({
    method: "PUT",
    url: expect.stringContaining("/api/v1/admin/notice-categories/display-order"),
    body: { categoryIds: [8, 7] }
  }));
  expect(requests).toContainEqual(expect.objectContaining({
    method: "DELETE",
    url: expect.stringContaining("/api/v1/admin/notice-categories/7")
  }));
});

test("1:1 문의 상세 화면은 답변 등록 payload를 보낸다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installSupportInquiryMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "1:1 문의" }).click();
  await expect(page.getByRole("heading", { name: "1:1 문의 목록" })).toBeVisible();
  const inquiryRow = page.getByRole("row", { name: /결제 문의/ });
  await expect(inquiryRow.getByRole("link", { name: "상세" })).toHaveCount(0);
  await inquiryRow.click();
  await expect(page.getByRole("heading", { name: "1:1 문의 상세" })).toBeVisible();
  await page.getByLabel("답변 내용").fill("확인 후 조치했습니다.");
  await page.getByRole("button", { name: "답변 저장" }).click();

  expect(requests).toContainEqual(expect.objectContaining({
    method: "PATCH",
    url: expect.stringContaining("/api/v1/admin/support-inquiries/91/answer"),
    body: { answer: "확인 후 조치했습니다." }
  }));
});

async function installNoticeMocks(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
  await page.route("**/api/v1/admin/notices**", async (route: Route): Promise<void> => {
    const request = route.request();
    const pathname = new URL(request.url()).pathname;
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });

    if (request.method() === "POST") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleNotice("maintenance-2026-05") }, 201);
      return;
    }

    if (request.method() === "DELETE") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: null }, 204);
      return;
    }

    if (request.method() === "GET" && /\/api\/v1\/admin\/notices\/[^/]+$/.test(pathname)) {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleNotice("maintenance") });
      return;
    }

    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: { count: 1, next: null, previous: null, results: [sampleNotice("maintenance")] }
    });
  });
}

async function installNoticeCategoryMocks(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
  await page.route("**/api/v1/admin/notice-categories**", async (route: Route): Promise<void> => {
    const request = route.request();
    const pathname = new URL(request.url()).pathname;
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });

    if (request.method() === "PUT" && pathname.endsWith("/display-order")) {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: [sampleCategory(8, "update", "서비스 업데이트", 10), sampleCategory(7, "maintenance", "운영", 20)]
      });
      return;
    }

    if (request.method() === "POST" || request.method() === "PUT") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleCategory(7, "maintenance", "운영", 10) }, request.method() === "POST" ? 201 : 200);
      return;
    }

    if (request.method() === "DELETE") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: null }, 204);
      return;
    }

    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: {
        count: 2,
        next: null,
        previous: null,
        results: [sampleCategory(7, "maintenance", "운영", 10), sampleCategory(8, "update", "서비스 업데이트", 20)]
      }
    });
  });
}

async function installSupportInquiryMocks(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
  await page.route("**/api/v1/admin/support-inquiries**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });

    if (request.url().includes("/answer")) {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: { ...sampleInquiry(), status: "ANSWERED", answer: "확인 후 조치했습니다." } });
      return;
    }

    if (/support-inquiries\/91$/.test(new URL(request.url()).pathname)) {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleInquiry() });
      return;
    }

    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: { count: 1, next: null, previous: null, results: [sampleInquiry()] }
    });
  });
}

function sampleNotice(id: string): unknown {
  return {
    id,
    title: "서비스 점검 안내",
    summary: "정기 점검 안내입니다.",
    content: ["점검 시간: 02:00", "영향 범위: 회의록 생성"],
    category: "maintenance",
    categoryId: 7,
    categoryLabel: "운영",
    audience: "ALL",
    isPinned: true,
    isNew: true,
    publishedAt: "2026-05-01T10:00:00",
    createdAt: "2026-05-01T10:00:00",
    updatedAt: "2026-05-02T10:00:00"
  };
}

function sampleCategory(id: number, code: string, label: string, displayOrder: number): unknown {
  return {
    id,
    code,
    label,
    displayOrder,
    isActive: true,
    createdAt: "2026-05-01T10:00:00",
    updatedAt: "2026-05-02T10:00:00"
  };
}

function sampleInquiry(): Record<string, unknown> {
  return {
    id: 91,
    userId: 21,
    userEmail: "user@example.com",
    title: "결제 문의",
    content: "영수증을 확인하고 싶습니다.",
    createdAt: "2026-05-01T10:00:00",
    status: "PENDING",
    answer: null,
    answeredByUserId: null,
    answeredAt: null
  };
}
