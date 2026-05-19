import { expect, test, type Page, type Route } from "@playwright/test";

interface ApiRequestRecord {
  method: string;
  url: string;
  body: unknown;
}

function parseRequestBody(route: Route): unknown {
  const rawBody = route.request().postData();

  if (!rawBody) {
    return null;
  }

  return JSON.parse(rawBody) as unknown;
}

async function fulfillJson(route: Route, body: unknown, status: number = 200): Promise<void> {
  await route.fulfill({
    status,
    contentType: "application/json",
    body: JSON.stringify(body)
  });
}

async function installAdminApiMocks(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
  await page.route("**/api/v1/auth/login", async (route: Route): Promise<void> => {
    requests.push({
      method: route.request().method(),
      url: route.request().url(),
      body: parseRequestBody(route)
    });
    await fulfillJson(route, {
      accessToken: "admin-access-token",
      refreshToken: "admin-refresh-token"
    });
  });

  await page.route("**/api/v1/users/me/profile", async (route: Route): Promise<void> => {
    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: {
        id: 1,
        email: "admin@example.com",
        username: "관리자",
        type: "ADMIN",
        isActive: true
      }
    });
  });

  await page.route("**/api/v1/admin/orders**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });
    const pathname = new URL(request.url()).pathname;

    if (pathname === "/api/v1/admin/orders/overview") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleOrderOverview() });
      return;
    }

    if (request.method() === "PUT") {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: sampleOrder("PAID")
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
        results: [sampleOrder("PENDING")]
      }
    });
  });

  await page.route("**/api/v1/admin/products**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });

    if (request.method() === "DELETE") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: null }, 200);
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
          id: 11,
          name: "크레딧 100개",
          amount: 100,
          price: 10000,
          resourceType: "CREDIT",
          createdAt: "2026-05-01T10:00:00",
          updatedAt: "2026-05-02T10:00:00"
        }]
      }
    });
  });

  await page.route("**/api/v1/admin/users**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });
    const pathname = new URL(request.url()).pathname;

    if (pathname === "/api/v1/admin/users/overview") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleUserOverview() });
      return;
    }

    if (
      request.url().includes("/suspend") ||
      request.url().includes("/reactivate") ||
      request.url().includes("/admin-role/grant") ||
      request.url().includes("/admin-role/revoke")
    ) {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: null }, 204);
      return;
    }

    if (request.method() === "POST" && pathname === "/api/v1/admin/users") {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: {
          id: 23,
          email: "new-admin@example.com",
          username: "새 관리자",
          type: "ADMIN",
          isActive: true,
          createdAt: "2026-05-03T10:00:00",
          updatedAt: "2026-05-03T10:00:00",
          termsOfService: null,
          privacyPolicy: null,
          over14: null,
          marketingOptIn: null
        }
      }, 201);
      return;
    }

    if (request.method() === "GET" && pathname === "/api/v1/admin/users/23") {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: {
          id: 23,
          email: "new-admin@example.com",
          username: "새 관리자",
          type: "ADMIN",
          isActive: true,
          createdAt: "2026-05-03T10:00:00",
          updatedAt: "2026-05-03T10:00:00",
          termsOfService: null,
          privacyPolicy: null,
          over14: null,
          marketingOptIn: null
        }
      });
      return;
    }

    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: {
        count: 2,
        next: null,
        previous: null,
        results: [{
          id: 21,
          email: "user@example.com",
          username: "홍길동",
          type: "USER",
          isActive: true,
          createdAt: "2026-05-01T10:00:00",
          updatedAt: "2026-05-02T10:00:00"
        }, {
          id: 22,
          email: "admin-target@example.com",
          username: "관리 대상",
          type: "ADMIN",
          isActive: true,
          createdAt: "2026-05-01T11:00:00",
          updatedAt: "2026-05-02T11:00:00"
        }]
      }
    });
  });

  await page.route("**/api/v1/admin/credits/overview", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });
    await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleCreditOverview() });
  });

  await page.route("**/api/v1/admin/credits/users**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });

    if (request.method() === "POST") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: null });
      return;
    }

    if (new URL(request.url()).pathname.endsWith("/logs")) {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: { count: 0, next: null, previous: null, results: [] }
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
          username: "홍길동",
          companyId: 100,
          companyName: "IDEA 회의록",
          creditBalance: 500,
          storageBytes: 1073741824,
          storageExpiresAt: null,
          walletUpdatedAt: "2026-05-02T10:00:00"
        }]
      }
    });
  });

  await page.route("**/api/v1/admin/minutes/overview", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });
    await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleMinutesOverview() });
  });

  await page.route("**/api/v1/admin/minutes/vendors**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });

    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: [{
        id: 31,
        vendorName: "Google Vertex",
        configAlias: "primary-vertex",
        baseUrl: "https://vertex.googleapis.com",
        apiKey: "secret-api-key",
        adminKey: "secret-admin-key",
        projectId: "meeting-flow",
        organizationId: "example-org",
        modelName: "gemini-2.5-pro",
        config: { temperature: 0.2 },
        isActive: true,
        createdAt: "2026-05-01T10:00:00",
        updatedAt: "2026-05-02T10:00:00"
      }]
    });
  });

  await page.route("**/api/v1/admin/notices**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });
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
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });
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
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });
    const pathname = new URL(request.url()).pathname;

    if (pathname === "/api/v1/admin/support-inquiries/overview") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleSupportOverview() });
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
        }]
      }
    });
  });
}

function sampleOrder(status: string): unknown {
  return {
    id: 101,
    userId: 21,
    userEmail: "user@example.com",
    username: "홍길동",
    totalPrice: 10000,
    status,
    createdAt: "2026-05-01T10:00:00",
    updatedAt: "2026-05-02T10:00:00",
    orderItems: [{
      id: 501,
      productId: 11,
      productName: "크레딧 100개",
      quantity: 1,
      price: 10000
    }]
  };
}

function sampleOrderOverview(): unknown {
  return {
    generatedAt: "2026-05-12T12:15:00",
    today: {
      orderCount: 3,
      paidRevenue: 15000
    },
    trends: [
      { date: "2026-05-11", orderCount: 1, paidRevenue: 5000, failedOrCancelledCount: 0 },
      { date: "2026-05-12", orderCount: 3, paidRevenue: 15000, failedOrCancelledCount: 1 }
    ],
    failedOrders: [{
      id: 101,
      userEmail: "order@example.com",
      totalPrice: 9000,
      status: "FAILED",
      updatedAt: "2026-05-12T10:00:00"
    }],
    recentOrders: [{
      id: 102,
      userEmail: "recent-order@example.com",
      totalPrice: 12000,
      status: "PAID",
      createdAt: "2026-05-12T12:10:00"
    }]
  };
}

function sampleUserOverview(): unknown {
  return {
    generatedAt: "2026-05-12T12:15:00",
    newUserCount: 2,
    suspendedUserCount: 1,
    trends: [
      { date: "2026-05-11", newUserCount: 1 },
      { date: "2026-05-12", newUserCount: 2 }
    ]
  };
}

function sampleSupportOverview(): unknown {
  return {
    generatedAt: "2026-05-12T12:15:00",
    pendingInquiryCount: 4,
    trends: [
      { date: "2026-05-11", createdCount: 1, answeredCount: 1 },
      { date: "2026-05-12", createdCount: 2, answeredCount: 1 }
    ],
    pendingInquiries: [{
      id: 91,
      title: "결제 문의",
      userEmail: "support@example.com",
      createdAt: "2026-05-12T09:00:00"
    }],
    recentInquiries: [{
      id: 92,
      title: "최근 문의",
      userEmail: "recent-support@example.com",
      status: "PENDING",
      createdAt: "2026-05-12T12:11:00"
    }]
  };
}

function sampleMinutesOverview(): unknown {
  return {
    generatedAt: "2026-05-12T12:15:00",
    failedProcessingCount: 1,
    activeVendorCount: 1,
    totalVendorCount: 2,
    trends: [
      { date: "2026-05-11", succeededCount: 2, failedCount: 0 },
      { date: "2026-05-12", succeededCount: 1, failedCount: 1 }
    ],
    failedProcessingJobs: [{
      id: 301,
      sessionId: 77,
      userId: 11,
      userEmail: "failed-user@example.com",
      username: "실패 사용자",
      companyId: 21,
      companyName: "실패 회사",
      status: "FAILED",
      sttStatus: "SUCCEEDED",
      minutesStatus: "FAILED",
      errorMessage: "minutes failed",
      updatedAt: "2026-05-12T11:00:00"
    }],
    vendorAlerts: [{
      id: 51,
      vendorName: "Google Vertex",
      configAlias: "primary-vertex",
      active: false,
      updatedAt: "2026-05-12T12:00:00"
    }]
  };
}

function sampleCreditOverview(): unknown {
  return {
    generatedAt: "2026-05-12T12:15:00",
    lowCreditWalletCount: 3,
    storageExpiringWalletCount: 4,
    trends: [
      { date: "2026-05-11", purchasedCredit: 50, usedCredit: 10, adminAdjustedCredit: 0 },
      { date: "2026-05-12", purchasedCredit: 100, usedCredit: 30, adminAdjustedCredit: 10 }
    ],
    walletAlerts: [{
      companyId: 61,
      companyName: "저크레딧 회사",
      creditBalance: 8,
      storageBytes: 0,
      storageExpiresAt: null,
      reason: "LOW_CREDIT"
    }]
  };
}

test("관리자는 전용 로그인 후 대시보드와 핵심 관리 화면을 탐색할 수 있다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installAdminApiMocks(page, requests);

  await page.goto("/");

  await expect(page.getByRole("heading", { name: "관리자 로그인" })).toBeVisible();
  await page.getByLabel("관리자 이메일").fill("admin@example.com");
  await page.getByLabel("비밀번호").fill("password123");
  await page.getByRole("button", { name: "관리자 로그인" }).click();

  await expect(page.getByRole("heading", { name: "관리자 대시보드" })).toBeVisible();
  await expect(page.getByText("오늘 매출", { exact: true })).toBeVisible();
  await expect(page.getByText("신규 사용자", { exact: true })).toBeVisible();
  await expect(page.getByText("대기 문의", { exact: true })).toBeVisible();
  await expect(page.getByText("처리 실패", { exact: true })).toBeVisible();
  await expect(page.getByRole("heading", { name: "30일 주문/매출 추이" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "30일 사용자 증가 추이" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "운영 작업 큐" })).toBeVisible();
  await expect(page.getByText("failed-user@example.com")).toBeVisible();
  await expect(page.getByText(/실패 사용자 · 실패 회사 · 세션 77/)).toBeVisible();
  await expect(page.getByText("minutes failed")).toBeVisible();
  await expect(page.getByRole("heading", { name: "시스템/벤더 상태" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "최근 주문" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "최근 문의" })).toBeVisible();
  expect(requests.some((request: ApiRequestRecord): boolean => request.url.includes("/api/v1/admin/orders/overview"))).toBe(true);
  expect(requests.some((request: ApiRequestRecord): boolean => request.url.includes("/api/v1/admin/users/overview"))).toBe(true);
  expect(requests.some((request: ApiRequestRecord): boolean => request.url.includes("/api/v1/admin/support-inquiries/overview"))).toBe(true);
  expect(requests.some((request: ApiRequestRecord): boolean => request.url.includes("/api/v1/admin/minutes/overview"))).toBe(true);
  expect(requests.some((request: ApiRequestRecord): boolean => request.url.includes("/api/v1/admin/credits/overview"))).toBe(true);
  const legacyDashboardSummaryPath = ["/api/v1/admin", "dashboard", "summary"].join("/");
  expect(requests.some((request: ApiRequestRecord): boolean => request.url.includes(legacyDashboardSummaryPath))).toBe(false);
  await expect(page.getByText("전체 주문")).toHaveCount(0);
  await expect(page.getByText("운영 바로가기")).toHaveCount(0);
  await expect(page.getByText("시스템 상태")).toHaveCount(0);

  await page.getByRole("link", { name: "주문 관리" }).click();
  await expect(page.getByRole("heading", { name: "주문 목록" })).toBeVisible();
  await expect(page.getByText("크레딧 100개")).toBeVisible();

  await page.getByRole("link", { name: "상품 관리" }).click();
  await expect(page.getByRole("heading", { name: "상품 목록" })).toBeVisible();

  await page.getByRole("link", { name: "크레딧 관리" }).click();
  await expect(page.getByRole("heading", { name: "크레딧 관리" })).toBeVisible();

  await page.getByRole("link", { name: "사용자 관리" }).click();
  await expect(page.getByRole("heading", { name: "사용자 목록" })).toBeVisible();

  await expect(page.getByRole("link", { name: "시스템 프롬프트" })).toHaveCount(0);

  await page.getByRole("link", { name: "공지 관리" }).click();
  await expect(page.getByRole("heading", { name: "공지 관리" })).toBeVisible();
  await expect(page.getByRole("tab", { name: "공지" })).toHaveAttribute("aria-selected", "true");
  await expect(page.getByRole("link", { name: "공지 카테고리" })).toHaveCount(0);

  await page.getByRole("tab", { name: "카테고리" }).click();
  await expect(page.getByRole("heading", { name: "공지 카테고리" })).toBeVisible();
  await expect(page).toHaveURL(/\/notices\?tab=categories$/);
  await expect(page.locator(".sidebar-link-active")).toHaveCount(1);
  await expect(page.getByRole("link", { name: "공지 관리" })).toHaveClass(/sidebar-link-active/);

  await page.goto("/notice-categories");
  await expect(page).toHaveURL(/\/notices\?tab=categories$/);
  await expect(page.getByRole("heading", { name: "공지 카테고리" })).toBeVisible();

  await page.goto("/notices/categories");
  await expect(page).toHaveURL(/\/notices\?tab=categories$/);
  await expect(page.getByRole("heading", { name: "공지 카테고리" })).toBeVisible();

  await page.goto("/notices/new");
  await expect(page.getByRole("heading", { name: "공지 생성" })).toBeVisible();
  await expect(page.locator(".sidebar-link-active")).toHaveCount(1);
  await expect(page.getByRole("link", { name: "공지 관리" })).toHaveClass(/sidebar-link-active/);

  await page.getByRole("link", { name: "1:1 문의" }).click();
  await expect(page.getByRole("heading", { name: "1:1 문의 목록" })).toBeVisible();

  await page.getByRole("link", { name: "벤더 설정" }).click();
  await expect(page.getByRole("heading", { name: "벤더 설정 관리" })).toBeVisible();

  expect(requests.some((request: ApiRequestRecord): boolean => request.url.includes("/api/v1/auth/login"))).toBe(true);
});

test("사용자 관리는 관리자 권한 부여와 취소 API를 호출한다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installAdminApiMocks(page, requests);

  await page.goto("/");
  await page.getByLabel("관리자 이메일").fill("admin@example.com");
  await page.getByLabel("비밀번호").fill("password123");
  await page.getByRole("button", { name: "관리자 로그인" }).click();

  await page.getByRole("link", { name: "사용자 관리" }).click();
  await expect(page.getByRole("heading", { name: "사용자 목록" })).toBeVisible();
  await expect(page.locator("thead th")).toHaveText([
    "사용자 ID",
    "이메일",
    "사용자명",
    "사용자 유형",
    "관리자 권한",
    "계정 활성 여부",
    "생성일",
    "수정일",
    "작업"
  ]);

  const userRow = page.getByRole("row").filter({ hasText: "user@example.com" });
  const adminRow = page.getByRole("row").filter({ hasText: "admin-target@example.com" });
  await expect(userRow.locator("td").nth(3).getByLabel("사용자")).toBeVisible();
  await expect(userRow.locator("td").nth(3).locator(".badge")).toHaveCount(0);
  await expect(userRow.locator("td").nth(5).getByLabel("활성")).toBeVisible();
  await expect(userRow.locator("td").nth(5).locator(".badge")).toHaveCount(0);
  await expect(adminRow.locator("td").nth(3).getByLabel("관리자")).toBeVisible();
  await expect(adminRow.locator("td").nth(5).getByLabel("활성")).toBeVisible();
  await expect(userRow.locator("td").nth(4).getByRole("button", { name: "관리자 권한 부여" })).toBeVisible();
  await expect(adminRow.locator("td").nth(4).getByRole("button", { name: "관리자 권한 취소" })).toBeVisible();
  await expect(userRow.locator("td").nth(8).getByRole("button", { name: "관리자 권한 부여" })).toHaveCount(0);

  await page.getByRole("button", { name: "관리자 권한 부여" }).click();
  await expect(page.getByRole("dialog", { name: "관리자 권한 부여 확인" })).toBeVisible();
  await page.getByRole("button", { name: "권한 부여 확정" }).click();

  await page.getByRole("button", { name: "관리자 권한 취소" }).click();
  await expect(page.getByRole("dialog", { name: "관리자 권한 취소 확인" })).toBeVisible();
  await page.getByRole("button", { name: "권한 취소 확정" }).click();

  expect(requests).toContainEqual(expect.objectContaining({
    method: "POST",
    url: expect.stringContaining("/api/v1/admin/users/21/admin-role/grant")
  }));
  expect(requests).toContainEqual(expect.objectContaining({
    method: "POST",
    url: expect.stringContaining("/api/v1/admin/users/22/admin-role/revoke")
  }));
});

test("사용자 추가는 관리자 사용자 생성 API를 호출한다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installAdminApiMocks(page, requests);

  await page.goto("/");
  await page.getByLabel("관리자 이메일").fill("admin@example.com");
  await page.getByLabel("비밀번호").fill("password123");
  await page.getByRole("button", { name: "관리자 로그인" }).click();

  await page.getByRole("link", { name: "사용자 관리" }).click();
  await page.getByRole("link", { name: "사용자 생성" }).click();
  await page.getByLabel("이메일").fill("new-admin@example.com");
  await page.getByLabel("사용자명").fill("새 관리자");
  await page.getByLabel("비밀번호").fill("secure-password");
  await page.getByRole("button", { name: "사용자 생성" }).click();

  await expect(page).toHaveURL(/\/users\/23$/);
  expect(requests).toContainEqual(expect.objectContaining({
    method: "POST",
    url: expect.stringContaining("/api/v1/admin/users"),
    body: {
      email: "new-admin@example.com",
      username: "새 관리자",
      password: "secure-password"
    }
  }));
});
