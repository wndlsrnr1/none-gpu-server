import { expect, Page, Route, test } from "@playwright/test";

async function mockFindIdSuccess(page: Page): Promise<void> {
  await page.route("**/api/v1/auth/find-id", async (route: Route) => {
    const requestBody = route.request().postDataJSON() as {
      email: string;
      phoneNumber: string;
    };

    expect(requestBody.email).toBe("tester@example.com");
    expect(requestBody.phoneNumber).toBe("010-1234-5678");

    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        errorCode: null,
        errorMessage: null,
        body: { maskedEmail: "t****r@example.com" },
      }),
    });
  });
}

async function mockFindIdFailure(page: Page): Promise<void> {
  await page.route("**/api/v1/auth/find-id", async (route: Route) => {
    await route.fulfill({
      status: 404,
      contentType: "application/json",
      body: JSON.stringify({
        errorCode: "ACCOUNT_NOT_FOUND",
        errorMessage: "계정을 찾을 수 없습니다.",
        body: null,
      }),
    });
  });
}

test("@find-id shows masked email when email and phone match", async ({ page }) => {
  await mockFindIdSuccess(page);

  await page.goto("/find-id");
  await page.getByPlaceholder("이메일").fill("tester@example.com");
  await page.getByPlaceholder("휴대폰 번호").fill("010-1234-5678");
  await page.getByRole("button", { name: "확인" }).click();

  await expect(page.getByText("t****r@example.com")).toBeVisible();
});

test("@find-id shows generic error when account cannot be matched", async ({
  page,
}) => {
  await mockFindIdFailure(page);

  await page.goto("/find-id");
  await page.getByPlaceholder("이메일").fill("missing@example.com");
  await page.getByPlaceholder("휴대폰 번호").fill("010-9999-9999");
  await page.getByRole("button", { name: "확인" }).click();

  await expect(
    page.getByText("입력하신 정보와 일치하는 계정을 찾을 수 없습니다."),
  ).toBeVisible();
});
