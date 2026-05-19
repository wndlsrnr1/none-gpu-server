import { expect, test, type Page, type Route } from "@playwright/test";

interface ApiRequestRecord {
  method: string;
  url: string;
  body: unknown;
}

interface ElementBox {
  x: number;
  y: number;
  width: number;
  height: number;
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

async function getElementBox(page: Page, label: string): Promise<ElementBox> {
  const box = await page.getByLabel(label).boundingBox();

  if (box === null) {
    throw new Error(`${label} 요소의 위치를 확인할 수 없습니다.`);
  }

  return box;
}

async function expectQuantityAndPriceInputsAligned(page: Page): Promise<void> {
  const quantityBox = await getElementBox(page, "수량");
  const priceBox = await getElementBox(page, "가격");

  expect(Math.abs(quantityBox.y - priceBox.y)).toBeLessThanOrEqual(1);
}

async function login(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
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

  await page.goto("/login");
  await page.getByLabel("관리자 이메일").fill("admin@example.com");
  await page.getByLabel("비밀번호").fill("password123");
  await page.getByRole("button", { name: "관리자 로그인" }).click();
  await expect(page.getByRole("heading", { name: "관리자 대시보드" })).toBeVisible();
}

test("주문 상태 변경 모달은 관리자 주문 상태 API payload를 보낸다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installOrderMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "주문 관리" }).click();
  await page.getByRole("button", { name: "상태 변경" }).click();
  await expect(page.getByRole("dialog", { name: "주문 상태 변경" })).toBeVisible();
  await page.getByLabel("변경할 상태").selectOption("PAID");
  await page.getByRole("button", { name: "상태 저장" }).click();

  expect(requests).toContainEqual(expect.objectContaining({
    method: "PUT",
    body: { status: "PAID" }
  }));
});

test("주문 목록 row는 상세로 이동하고 상태 변경 버튼은 독립 동작한다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installOrderMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "주문 관리" }).click();
  const orderRow = page.getByRole("row", { name: /user@example\.com/ });
  await expect(orderRow.getByRole("link", { name: "상세" })).toHaveCount(0);
  await expect(orderRow.getByRole("button", { name: "상태 변경" })).toHaveCount(1);

  await orderRow.click();
  await expect(page.getByRole("heading", { name: "주문 상세" })).toBeVisible();

  await page.getByRole("link", { name: "주문 관리" }).click();
  await orderRow.getByRole("button", { name: "상태 변경" }).click();
  await expect(page.getByRole("dialog", { name: "주문 상태 변경" })).toBeVisible();
});

test("크레딧 관리 탭은 회사 기준 크레딧과 저장 용량 payload를 보낸다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installCreditMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "크레딧 관리" }).click();
  await expect(page.getByRole("heading", { name: "크레딧 관리" })).toBeVisible();
  await expect(page.getByText("현재 크레딧 500")).toBeVisible();

  const creditAccountRow = page.getByRole("row", { name: /user@example\.com/ });
  await expect(creditAccountRow.getByRole("button", { name: "로그 조회" })).toHaveCount(0);
  await creditAccountRow.click();
  await expect(page.getByText("운영 보정")).toBeVisible();

  await creditAccountRow.getByRole("button", { name: "회사 크레딧 조정" }).click();
  await page.getByLabel("조정 수량").fill("300");
  await page.getByLabel("사유").fill("운영 보정");
  await page.getByRole("button", { name: "크레딧 저장" }).click();

  await creditAccountRow.getByRole("button", { name: "회사 저장 용량 조정" }).click();
  await page.getByLabel("조정 용량").fill("1073741824");
  await page.getByLabel("사유").fill("프로모션 지급");
  await page.getByRole("button", { name: "저장 용량 저장" }).click();

  expect(requests).toContainEqual(expect.objectContaining({
    url: expect.stringContaining("/api/v1/admin/credits/users/21/credit-adjustments"),
    body: { amount: "300", description: "운영 보정" }
  }));
  expect(requests).toContainEqual(expect.objectContaining({
    url: expect.stringContaining("/api/v1/admin/credits/users/21/storage-adjustments"),
    body: { amountBytes: "1073741824", expiresAt: null, description: "프로모션 지급" }
  }));
});

test("상품 삭제와 벤더 활성화는 확인 흐름 뒤에 관리자 API를 호출한다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installProductAndVendorMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "상품 관리" }).click();
  await page.getByRole("button", { name: "삭제" }).click();
  await expect(page.getByRole("dialog", { name: "상품 삭제 확인" })).toBeVisible();
  await page.getByRole("button", { name: "삭제 확정" }).click();

  await page.getByRole("link", { name: "벤더 설정" }).click();
  const vendorRow = page.getByRole("row", { name: /Google Vertex/ });
  await expect(vendorRow.getByRole("button", { name: "수정" })).toHaveCount(0);
  await vendorRow.click();
  await expect(page.getByRole("dialog", { name: "벤더 설정 수정" })).toBeVisible();
  await page.getByRole("button", { name: "닫기" }).click();
  await page.getByRole("button", { name: "활성화" }).click();

  expect(requests).toContainEqual(expect.objectContaining({
    method: "DELETE",
    url: expect.stringContaining("/api/v1/admin/products/11")
  }));
  expect(requests).toContainEqual(expect.objectContaining({
    method: "POST",
    url: expect.stringContaining("/api/v1/admin/minutes/vendors/31/activate")
  }));
});

test("상품 목록 row는 상세로 이동하고 작업 컬럼은 수정 삭제만 제공한다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installProductAndVendorMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "상품 관리" }).click();

  const productRow = page.getByRole("row", { name: /크레딧 100개/ });
  await expect(productRow.getByRole("link", { name: "상세" })).toHaveCount(0);
  await expect(productRow.getByRole("link", { name: "수정" })).toHaveCount(1);
  await expect(productRow.getByRole("button", { name: "삭제" })).toHaveCount(1);

  await productRow.click();
  await expect(page.getByRole("heading", { name: "상품 상세" })).toBeVisible();

  await page.getByRole("link", { name: "상품 관리" }).click();
  await productRow.getByRole("link", { name: "수정" }).click();
  await expect(page.getByRole("heading", { name: "상품 수정" })).toBeVisible();
});

test("상품 생성과 수정 폼은 상품 타입에 맞는 수량 단위를 표시하고 기존 payload를 유지한다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installProductAndVendorMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "상품 관리" }).click();
  await page.getByRole("link", { name: "상품 생성" }).click();
  await expect(page.getByRole("heading", { name: "상품 생성" })).toBeVisible();
  await expect(page.getByText("분", { exact: true })).toBeVisible();
  await expectQuantityAndPriceInputsAligned(page);

  await page.getByLabel("상품 타입").selectOption("STORAGE_BYTE");
  await expect(page.getByText("bytes", { exact: true })).toBeVisible();

  await page.getByLabel("상품명").fill("스토리지 1GB");
  const productTypeYBeforeAmountInput = (await getElementBox(page, "상품 타입")).y;
  await page.getByLabel("수량").fill("1073741824");
  await expectQuantityAndPriceInputsAligned(page);
  expect((await getElementBox(page, "상품 타입")).y).toBe(productTypeYBeforeAmountInput);
  await page.getByLabel("가격").fill("9900");
  await page.getByRole("button", { name: "상품 생성" }).click();

  expect(requests).toContainEqual(expect.objectContaining({
    method: "POST",
    url: expect.stringContaining("/api/v1/admin/products"),
    body: {
      name: "스토리지 1GB",
      amount: "1073741824",
      price: "9900",
      resourceType: "STORAGE_BYTE"
    }
  }));

  await page.goto("/products/12/edit");
  await expect(page.getByRole("heading", { name: "상품 수정" })).toBeVisible();
  await expect(page.getByText("bytes", { exact: true })).toBeVisible();

  await page.getByLabel("상품 타입").selectOption("CREDIT");
  await expect(page.getByText("분", { exact: true })).toBeVisible();
  await page.getByLabel("수량").fill("120");
  await page.getByRole("button", { name: "상품 저장" }).click();

  expect(requests).toContainEqual(expect.objectContaining({
    method: "PUT",
    url: expect.stringContaining("/api/v1/admin/products/12"),
    body: {
      name: "스토리지 1GB",
      amount: "120",
      price: "9900",
      resourceType: "CREDIT"
    }
  }));
});

test("유저 관리 계정 상태 버튼은 현재 상태에 맞는 단일 액션만 보낸다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installUserStateMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "사용자 관리" }).click();
  await expect(page.getByRole("heading", { name: "사용자 목록" })).toBeVisible();

  const activeUserRow = page.getByRole("row", { name: /active@example\.com/ });
  const suspendedUserRow = page.getByRole("row", { name: /suspended@example\.com/ });

  await expect(activeUserRow.getByRole("link", { name: "상세" })).toHaveCount(0);
  await activeUserRow.click();
  await expect(page.getByRole("heading", { name: "사용자 상세" })).toBeVisible();

  await page.getByRole("link", { name: "사용자 관리" }).click();
  await expect(activeUserRow.getByRole("button", { name: "계정 정지" })).toHaveCount(1);
  await expect(activeUserRow.getByRole("button", { name: "계정 재활성화" })).toHaveCount(0);
  await expect(suspendedUserRow.getByRole("button", { name: "계정 정지" })).toHaveCount(0);
  await expect(suspendedUserRow.getByRole("button", { name: "계정 재활성화" })).toHaveCount(1);

  await activeUserRow.getByRole("button", { name: "계정 정지" }).click();
  await expect(page.getByRole("dialog", { name: "사용자 계정 정지 확인" })).toBeVisible();
  await page.getByRole("button", { name: "정지 확정" }).click();

  await suspendedUserRow.getByRole("button", { name: "계정 재활성화" }).click();
  await expect(page.getByRole("dialog", { name: "사용자 계정 재활성화 확인" })).toBeVisible();
  await page.getByRole("button", { name: "재활성화 확정" }).click();

  expect(requests).toContainEqual(expect.objectContaining({
    method: "POST",
    url: expect.stringContaining("/api/v1/admin/users/21/suspend")
  }));
  expect(requests).toContainEqual(expect.objectContaining({
    method: "POST",
    url: expect.stringContaining("/api/v1/admin/users/22/reactivate")
  }));
});

test("1:1 문의 목록 row는 상세로 이동하고 작업 컬럼을 노출하지 않는다", async ({ page }): Promise<void> => {
  const requests: Array<ApiRequestRecord> = [];
  await installWorkflowSupportInquiryMocks(page, requests);
  await login(page, requests);

  await page.getByRole("link", { name: "1:1 문의" }).click();
  await expect(page.getByRole("heading", { name: "1:1 문의 목록" })).toBeVisible();
  await expect(page.getByRole("columnheader", { name: "작업" })).toHaveCount(0);

  const inquiryRow = page.getByRole("row", { name: /결제 문의/ });
  await expect(inquiryRow.getByRole("link", { name: "상세" })).toHaveCount(0);
  await inquiryRow.click();
  await expect(page.getByRole("heading", { name: "1:1 문의 상세" })).toBeVisible();
});

async function installOrderMocks(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
  await page.route("**/api/v1/admin/orders**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });
    const pathname = new URL(request.url()).pathname;

    if (request.method() === "PUT") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: null });
      return;
    }

    if (request.method() === "GET" && pathname === "/api/v1/admin/orders/101") {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: sampleWorkflowOrder("PENDING")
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
        results: [sampleWorkflowOrder("PENDING")]
      }
    });
  });
}

function sampleWorkflowOrder(status: string): Record<string, unknown> {
  return {
    id: 101,
    userId: 21,
    userEmail: "user@example.com",
    username: "홍길동",
    totalPrice: 10000,
    status,
    createdAt: "2026-05-01T10:00:00",
    updatedAt: "2026-05-02T10:00:00",
    orderItems: [{ id: 501, productId: 11, productName: "크레딧 100개", quantity: 1, price: 10000 }]
  };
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

async function installUserStateMocks(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
  await page.route("**/api/v1/admin/users**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });
    const pathname = new URL(request.url()).pathname;

    if (request.url().includes("/suspend") || request.url().includes("/reactivate")) {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: null }, 204);
      return;
    }

    if (request.method() === "GET" && pathname === "/api/v1/admin/users/21") {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: sampleWorkflowUserDetail(21, "active@example.com", "활성 사용자", true)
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
          email: "active@example.com",
          username: "활성 사용자",
          type: "USER",
          isActive: true,
          createdAt: "2026-05-01T10:00:00",
          updatedAt: "2026-05-02T10:00:00"
        }, {
          id: 22,
          email: "suspended@example.com",
          username: "정지 사용자",
          type: "USER",
          isActive: false,
          createdAt: "2026-05-01T10:00:00",
          updatedAt: "2026-05-02T10:00:00"
        }]
      }
    });
  });
}

function sampleWorkflowUserDetail(
  id: number,
  email: string,
  username: string,
  isActive: boolean
): Record<string, unknown> {
  return {
    id,
    email,
    username,
    type: "USER",
    isActive,
    createdAt: "2026-05-01T10:00:00",
    updatedAt: "2026-05-02T10:00:00",
    phoneNumber: null,
    termsOfService: true,
    privacyPolicy: true,
    over14: true,
    marketingOptIn: false
  };
}

async function installCreditMocks(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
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
}

async function installWorkflowSupportInquiryMocks(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
  await page.route("**/api/v1/admin/support-inquiries**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });

    if (new URL(request.url()).pathname === "/api/v1/admin/support-inquiries/91") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: sampleWorkflowInquiry() });
      return;
    }

    await fulfillJson(route, {
      errorCode: null,
      errorMessage: null,
      body: { count: 1, next: null, previous: null, results: [sampleWorkflowInquiry()] }
    });
  });
}

function sampleWorkflowInquiry(): Record<string, unknown> {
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

async function installProductAndVendorMocks(page: Page, requests: Array<ApiRequestRecord>): Promise<void> {
  await page.route("**/api/v1/admin/products**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });
    const pathname = new URL(request.url()).pathname;

    if (request.method() === "DELETE") {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: null });
      return;
    }

    if (request.method() === "POST") {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: {
          id: 12,
          name: "스토리지 1GB",
          amount: 1073741824,
          price: 9900,
          resourceType: "STORAGE_BYTE",
          createdAt: "2026-05-03T10:00:00",
          updatedAt: "2026-05-03T10:00:00"
        }
      }, 201);
      return;
    }

    if (request.method() === "PUT" && pathname === "/api/v1/admin/products/12") {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: {
          id: 12,
          name: "스토리지 1GB",
          amount: 120,
          price: 9900,
          resourceType: "CREDIT",
          createdAt: "2026-05-03T10:00:00",
          updatedAt: "2026-05-04T10:00:00"
        }
      });
      return;
    }

    if (request.method() === "GET" && pathname === "/api/v1/admin/products/11") {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: {
          id: 11,
          name: "크레딧 100개",
          amount: 100,
          price: 10000,
          resourceType: "CREDIT",
          createdAt: "2026-05-01T10:00:00",
          updatedAt: "2026-05-02T10:00:00"
        }
      });
      return;
    }

    if (request.method() === "GET" && pathname === "/api/v1/admin/products/12") {
      await fulfillJson(route, {
        errorCode: null,
        errorMessage: null,
        body: {
          id: 12,
          name: "스토리지 1GB",
          amount: 1073741824,
          price: 9900,
          resourceType: "STORAGE_BYTE",
          createdAt: "2026-05-03T10:00:00",
          updatedAt: "2026-05-03T10:00:00"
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

  await page.route("**/api/v1/admin/minutes/vendors**", async (route: Route): Promise<void> => {
    const request = route.request();
    requests.push({ method: request.method(), url: request.url(), body: parseRequestBody(route) });

    if (request.url().includes("/activate")) {
      await fulfillJson(route, { errorCode: null, errorMessage: null, body: null });
      return;
    }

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
        isActive: false,
        createdAt: "2026-05-01T10:00:00",
        updatedAt: "2026-05-02T10:00:00"
      }]
    });
  });
}
