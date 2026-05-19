import { expect, test, Page, Route } from "@playwright/test";

test.beforeEach(async ({ page }: { page: Page }): Promise<void> => {
  await page.addInitScript((): void => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "test-access-token");
    localStorage.setItem("refreshToken", "test-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "9",
        name: "홍길동",
        email: "abc@naver.com",
      }),
    );
  });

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
            username: "홍길동",
            email: "abc@naver.com",
            phoneNumber: "010-1234-5678",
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
            creditBalance: 270,
            storageBytes: 0,
            storageExpiresAt: "",
            createdAt: "2026-04-24T00:00:00.000Z",
            updatedAt: "2026-04-24T00:00:00.000Z",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/dashboard/my-stats")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            totalUsedMinutes: 30,
            totalMeetingCount: 2,
            activeDepartmentCount: 1,
            totalAudioStorageBytes: Math.round(0.86 * 1024 ** 3),
            storedDocumentCount: 0,
          },
        }),
      });
      return;
    }

    if (path.endsWith("/wallet/transactions")) {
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
                id: "payment-1",
                amount: 300,
                price: 29800,
                transactionType: "PURCHASE",
                resourceType: "CREDIT",
                createdAt: "2026-04-24T06:30:00.000Z",
              },
              {
                id: "payment-2",
                amount: 300,
                price: 29800,
                transactionType: "PURCHASE",
                resourceType: "CREDIT",
                createdAt: "2026-04-23T06:30:00.000Z",
              },
              {
                id: "payment-3",
                amount: 300,
                price: 29800,
                transactionType: "PURCHASE",
                resourceType: "CREDIT",
                createdAt: "2026-04-22T06:30:00.000Z",
              },
              {
                id: "payment-4",
                amount: 300,
                price: 29800,
                transactionType: "PURCHASE",
                resourceType: "CREDIT",
                createdAt: "2026-04-21T06:30:00.000Z",
              },
            ],
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes") && method === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: 2,
            results: [
              {
                id: "minutes-1",
                sessionId: "session-1",
                title: "정기 회의",
                meetingAt: "2026-04-24T09:00:00.000Z",
                summary: "요약",
                createdAt: "2026-04-24T09:00:00.000Z",
              },
              {
                id: "minutes-2",
                sessionId: "session-2",
                title: "기획 회의",
                meetingAt: "2026-04-17T09:00:00.000Z",
                summary: "요약",
                createdAt: "2026-04-17T09:00:00.000Z",
              },
            ],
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
});

test("credit route renders the usage confirmation and charge design", async ({ page }: { page: Page }): Promise<void> => {
  await page.setViewportSize({ width: 360, height: 851 });
  await page.goto("/credit");

  await expect(page.getByRole("heading", { name: "이용확인 및 충전" })).toBeVisible();
  await expect(page.getByRole("button", { name: "뒤로가기" })).toBeVisible();
  await expect(page.getByText("스타터 패키지 이용중")).toBeVisible();
  await expect(page.getByText("남은 이용 시간")).toBeVisible();
  await expect(page.getByText("4시간 30분")).toBeVisible();
  await expect(page.getByText("/5시간")).toBeVisible();
  await expect(page.getByText("90%")).toBeVisible();
  await expect(page.getByText("총 이용시간")).toBeVisible();
  await expect(page.getByText("0시간 30분")).toBeVisible();
  await expect(page.getByText("총 회의 횟수")).toBeVisible();
  await expect(page.getByText("2회")).toBeVisible();
  await expect(page.getByText("활성 부서")).toBeVisible();
  await expect(page.getByText("1개")).toBeVisible();
  await expect(page.getByText("회의 생성 추이")).toBeVisible();
  await expect(page.getByText("최근 15일간의 회의록 생성 통계")).toBeVisible();
  await expect(page.getByTestId("credit-usage-chart-bar")).toHaveCount(15);
  await expect(page.getByText("1일")).toBeVisible();
  await expect(page.getByText("8일")).toBeVisible();
  await expect(page.getByText("15일", { exact: true })).toBeVisible();
  await expect(page.getByText("결제 내역")).toBeVisible();
  await expect(page.getByText("29,800원 · 스타터 패키지")).toHaveCount(3);
  await expect(page.getByText("2026.04.24 15:30")).toBeVisible();
  await expect(page.getByText("결제 완료")).toHaveCount(3);
});

test("credit route keeps navigation and payment history interactions", async ({ page }: { page: Page }): Promise<void> => {
  await page.setViewportSize({ width: 360, height: 851 });
  await page.goto("/credit");

  await page.getByRole("button", { name: "충전" }).click();
  await expect(page).toHaveURL(/\/credit\/purchase$/);

  await page.goto("/credit");
  await expect(page.getByText("29,800원 · 스타터 패키지")).toHaveCount(3);
  await page.getByRole("button", { name: "더보기" }).click();
  await expect(page.getByText("29,800원 · 스타터 패키지")).toHaveCount(4);

  await page.goto("/profile");
  await page.getByRole("link", { name: "이용 확인 및 충전" }).click();
  await expect(page).toHaveURL(/\/credit$/);

  await page.getByRole("button", { name: "뒤로가기" }).click();
  await expect(page).toHaveURL(/\/profile$/);
});
