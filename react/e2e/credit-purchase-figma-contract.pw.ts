import { expect, test, Page, Route } from "@playwright/test";

let createdOrderProductIds: number[] = [];
let createdPaymentAmounts: number[] = [];
let confirmedOrderIds: number[] = [];

async function seedAuth(page: Page): Promise<void> {
  await page.addInitScript((): void => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "test-access-token");
    localStorage.setItem("refreshToken", "test-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "9",
        name: "결제 계약 테스터",
        email: "credit-purchase@test.dev",
      }),
    );
  });
}

async function mockCreditPurchaseApis(page: Page): Promise<void> {
  await page.route("**/api/v1/**", async (route: Route): Promise<void> => {
    const url = new URL(route.request().url());
    const path = url.pathname;
    const method = route.request().method();

    if (path.endsWith("/users/me/profile")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 9,
            username: "결제 계약 테스터",
            email: "credit-purchase@test.dev",
            phoneNumber: "010-1111-2222",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/products") && method === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: 4,
            results: [
              {
                id: 20,
                name: "스탠다드 패키지",
                amount: 1200,
                price: 29800,
                resourceType: "CREDIT",
                createdAt: "2026-04-24T00:00:00.000Z",
                updatedAt: "2026-04-24T00:00:00.000Z",
              },
              {
                id: 100,
                name: "엔터프라이즈 패키지",
                amount: 6000,
                price: 119000,
                resourceType: "CREDIT",
                createdAt: "2026-04-24T00:00:00.000Z",
                updatedAt: "2026-04-24T00:00:00.000Z",
              },
              {
                id: 25,
                name: "스탠다드 월간 패키지",
                amount: 1500,
                price: 29800,
                resourceType: "CREDIT",
                createdAt: "2026-04-24T00:00:00.000Z",
                updatedAt: "2026-04-24T00:00:00.000Z",
              },
              {
                id: 120,
                name: "엔터프라이즈 월간 패키지",
                amount: 7200,
                price: 119000,
                resourceType: "CREDIT",
                createdAt: "2026-04-24T00:00:00.000Z",
                updatedAt: "2026-04-24T00:00:00.000Z",
              },
            ],
          },
        }),
      });
      return;
    }

    if (path.endsWith("/orders") && method === "POST") {
      const requestBody = route.request().postDataJSON() as {
        orderItems: Array<{ productId: number; quantity: number }>;
      };
      createdOrderProductIds = requestBody.orderItems.map((item): number => item.productId);

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 900,
            totalPrice: 29800,
            orderItems: [
              {
                id: 1,
                productId: 20,
                productName: "스탠다드 패키지",
                quantity: 1,
                price: 29800,
              },
            ],
            status: "PENDING",
            createdAt: "2026-04-24T00:00:00.000Z",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/payments") && method === "POST") {
      const requestBody = route.request().postDataJSON() as {
        orderId: number;
        amount: number;
        paymentMethod: string;
      };
      createdPaymentAmounts.push(requestBody.amount);

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 700,
            orderId: requestBody.orderId,
            amount: requestBody.amount,
            pgTransactionId: "mock-payment-key",
            status: "SUCCESS",
            pgProvider: "MOCK",
            createdAt: "2026-04-24T00:00:00.000Z",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/payments/success") && method === "POST") {
      const requestBody = route.request().postDataJSON() as {
        paymentKey: string;
        orderId: number;
      };
      confirmedOrderIds.push(requestBody.orderId);

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 700,
            orderId: requestBody.orderId,
            amount: 29800,
            pgTransactionId: requestBody.paymentKey,
            status: "SUCCESS",
            pgProvider: "MOCK",
            createdAt: "2026-04-24T00:00:00.000Z",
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
        body: {},
      }),
    });
  });
}

test.beforeEach(async ({ page }: { page: Page }): Promise<void> => {
  createdOrderProductIds = [];
  createdPaymentAmounts = [];
  confirmedOrderIds = [];
  await seedAuth(page);
  await mockCreditPurchaseApis(page);
});

test("credit purchase route matches the Figma list and success modal contract", async ({ page }: { page: Page }): Promise<void> => {
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto("/credit/purchase");

  await expect(page.getByRole("heading", { name: "충전하기" })).toHaveCount(2);
  await expect(page.getByText("필요한 만큼 충전하고 스마트하게 회의를 관리하세요.")).toBeVisible();
  await expect(page.getByTestId("credit-package-starter")).toBeDisabled();
  await expect(page.getByText("스타터 패키지")).toBeVisible();
  await expect(page.getByText("기본 무료 이용")).toBeVisible();
  await expect(page.getByText("스탠다드 패키지")).toBeVisible();
  await expect(page.getByText("20시간 이용권")).toBeVisible();
  await expect(page.getByText("엔터프라이즈 패키지")).toBeVisible();
  await expect(page.getByText("스탠다드 정기구독형")).toBeVisible();
  await expect(page.getByText("엔터프라이즈 정기구독형")).toBeVisible();

  const purchaseButton = page.getByRole("button", { name: "결제 확정" });
  await expect(purchaseButton).toBeDisabled();
  await expect(purchaseButton).toHaveClass(/bg-\[#EEF2F6\]/);

  await page.getByTestId("credit-package-standard").click();
  await expect(page.getByTestId("credit-package-standard")).toHaveAttribute("aria-pressed", "true");
  await expect(page.getByTestId("credit-package-standard")).toHaveClass(/border-\[#2B7FFF\]/);
  await expect(purchaseButton).toBeEnabled();
  await expect(purchaseButton).toHaveClass(/bg-\[#2B7FFF\]/);

  await purchaseButton.click();

  await expect(page.getByRole("dialog", { name: "결제 성공" })).toBeVisible();
  await expect(page.getByText("20시간 충전이 완료되었습니다.")).toBeVisible();
  expect(createdOrderProductIds).toEqual([20]);
  expect(createdPaymentAmounts).toEqual([29800]);
  expect(confirmedOrderIds).toEqual([900]);

  await page.getByRole("button", { name: "확인" }).click();
  await expect(page).toHaveURL(/\/credit$/);
});
