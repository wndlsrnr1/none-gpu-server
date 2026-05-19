import { expect, Page, Route, test } from "@playwright/test";

async function assertNoHorizontalOverflow(page: Page): Promise<void> {
  const hasOverflow = await page.evaluate(() => {
    return document.documentElement.scrollWidth > window.innerWidth;
  });

  expect(hasOverflow).toBe(false);
}

async function mockFindIdSuccess(page: Page): Promise<void> {
  await page.route("**/api/v1/auth/find-id", async (route: Route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        errorCode: null,
        errorMessage: null,
        body: { maskedEmail: "ab***4@naver.com" },
      }),
    });
  });
}

async function mockSignupEmailRequest(page: Page): Promise<void> {
  await page.route(
    "**/api/v1/registration/email-verification/request",
    async (route: Route) => {
      await route.fulfill({ status: 204 });
    },
  );
}

async function mockSignupVerificationFailure(page: Page): Promise<void> {
  await page.route(
    "**/api/v1/registration/email-verification/verify",
    async (route: Route) => {
      await route.fulfill({
        status: 400,
        contentType: "application/json",
        body: JSON.stringify({ message: "인증번호가 올바르지 않습니다." }),
      });
    },
  );
}

async function mockSignupVerificationSuccess(page: Page): Promise<void> {
  await page.route(
    "**/api/v1/registration/email-verification/verify",
    async (route: Route) => {
      await route.fulfill({ status: 204 });
    },
  );
}

async function mockSignupComplete(page: Page): Promise<void> {
  await page.route("**/api/v1/registration/signup", async (route: Route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        accessToken: "test-access-token",
        refreshToken: "test-refresh-token",
      }),
    });
  });

  await page.route("**/api/v1/users/me/profile", async (route: Route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        body: {
          id: 1,
          email: "tester@example.com",
          username: "tester",
          credit: 0,
        },
      }),
    });
  });
}

async function advanceSignupToVerification(page: Page): Promise<void> {
  await mockSignupEmailRequest(page);
  await page.goto("/signup");
  await page.getByLabel("[필수] 이용약관").check();
  await page.getByLabel("[필수] 개인정보 처리방침").check();
  await page.getByLabel("[필수] 만 14세 이상입니다").check();
  await page.getByRole("button", { name: "다음" }).click();
  await page.getByPlaceholder("이메일").fill("tester@example.com");
  await page.getByRole("button", { name: "인증번호 받기" }).click();
  await expect(page.getByRole("heading", { name: "회원가입" })).toBeVisible();
}

test("@auth-figma login matches Figma mobile auth structure", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 800 });

  await page.goto("/login");

  const logo = page.getByRole("img", { name: "Meeting Flow" });
  await expect(logo).toBeVisible();
  await expect(logo).toHaveAttribute("src", /meeting-flow-logo\.svg$/);

  await expect(page.getByPlaceholder("이메일")).toBeVisible();
  await expect(page.getByPlaceholder("비밀번호")).toBeVisible();
  await expect(page.getByRole("button", { name: "로그인", exact: true })).toBeVisible();

  const emailFieldFrame = page.getByPlaceholder("이메일").locator("xpath=ancestor::span[1]");
  await page.getByPlaceholder("이메일").fill("tester@example.com");
  await expect(emailFieldFrame).toHaveCSS("border-color", "rgb(227, 232, 239)");
  await expect(emailFieldFrame).not.toHaveCSS("box-shadow", /43, 127, 255/);

  await expect(page.getByTestId("auth-input-icon-mail")).toHaveAttribute(
    "src",
    /mail-02\.svg$/,
  );
  await expect(page.getByTestId("auth-input-icon-lock")).toHaveAttribute(
    "src",
    /lock-01\.svg$/,
  );
  await expect(page.getByTestId("auth-password-visibility-icon")).toHaveAttribute(
    "src",
    /eye-off\.svg$/,
  );

  await expect(page.getByTestId("social-login-google")).toBeVisible();
  await expect(page.getByTestId("social-login-naver")).toBeVisible();
  await expect(page.getByTestId("social-login-kakao")).toBeVisible();
  await expect(page.getByTestId("social-login-apple")).toBeVisible();

  const socialProviders = await page
    .getByTestId(/^social-login-/)
    .evaluateAll((buttons) =>
      buttons.map((button) => button.getAttribute("data-provider")),
    );

  expect(socialProviders).toEqual(["google", "naver", "kakao", "apple"]);

  const socialAssets = await page
    .getByTestId(/^social-login-/)
    .locator("img")
    .evaluateAll((images) =>
      images.map((image) => image.getAttribute("src")),
    );

  expect(socialAssets).toEqual([
    "/assets/auth/social-google.svg",
    "/assets/auth/social-naver.svg",
    "/assets/auth/social-kakao.svg",
    "/assets/auth/social-apple.svg",
  ]);

  page.once("dialog", async (dialog) => {
    expect(dialog.message()).toBe("준비중입니다");
    await dialog.dismiss();
  });
  await page.getByTestId("social-login-google").click();

  await assertNoHorizontalOverflow(page);
});

test("@auth-figma signup terms card enables next after required agreements", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 800 });

  await page.goto("/signup");

  await expect(page.getByRole("button", { name: "뒤로 가기" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "약관 동의" })).toBeVisible();
  await expect(page.getByText("서비스 이용을 위해 약관에 동의해주세요.")).toBeVisible();

  const agreementCard = page.getByTestId("auth-agreement-card");
  await expect(agreementCard).toBeVisible();
  await expect(agreementCard).toHaveCSS("background-color", "rgb(255, 255, 255)");
  await expect(agreementCard).toHaveCSS("border-radius", "12px");
  await expect(agreementCard.locator(":scope > div").first()).toHaveCSS(
    "background-color",
    "rgb(227, 232, 239)",
  );

  const nextButton = page.getByRole("button", { name: "다음" });
  await expect(nextButton).toBeDisabled();
  await expect(nextButton).toHaveCSS("background-color", "rgb(238, 242, 246)");

  await page.getByLabel("[필수] 이용약관").check();
  await page.getByLabel("[필수] 개인정보 처리방침").check();
  await page.getByLabel("[필수] 만 14세 이상입니다").check();

  await expect(nextButton).toBeEnabled();

  await page.getByLabel("전체 동의").check();

  await expect(page.getByLabel("[필수] 이용약관")).toBeChecked();
  await expect(page.getByLabel("[필수] 개인정보 처리방침")).toBeChecked();
  await expect(page.getByLabel("[필수] 만 14세 이상입니다")).toBeChecked();
  await expect(page.getByLabel("[선택] 마케팅 정보 수신")).toBeChecked();
  await expect(nextButton).toBeEnabled();

  await page.getByLabel("전체 동의").uncheck();

  await expect(nextButton).toBeDisabled();
  await assertNoHorizontalOverflow(page);
});

test("@auth-figma signup verification matches image states", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await mockSignupVerificationFailure(page);
  await advanceSignupToVerification(page);

  await expect(page.getByRole("button", { name: "뒤로 가기" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "회원가입" })).toBeVisible();
  await expect(page.getByText("이메일로 받은 인증번호를 입력하세요")).toBeVisible();
  await expect(page.getByText("인증번호", { exact: true })).toBeVisible();
  await expect(page.getByText(/0?\d:[0-5]\d/)).toBeVisible();
  await expect(page.getByRole("button", { name: "인증하기" })).toBeVisible();
  await expect(page.getByRole("button", { name: "인증번호 재발송" })).toBeVisible();

  const codeInputFrame = page.getByPlaceholder("인증번호").locator("xpath=ancestor::span[1]");
  await expect(codeInputFrame).toHaveCSS("border-color", "rgb(227, 232, 239)");

  await page.getByPlaceholder("인증번호").fill("12345");
  await page.getByRole("button", { name: "인증하기" }).click();

  await expect(codeInputFrame).toHaveCSS("border-color", "rgb(255, 90, 95)");
  await expect(page.getByText("인증번호가 올바르지 않습니다.")).toBeVisible();
  await assertNoHorizontalOverflow(page);
});

test("@auth-figma signup complete matches image state", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await mockSignupVerificationSuccess(page);
  await mockSignupComplete(page);
  await advanceSignupToVerification(page);

  await page.getByPlaceholder("인증번호").fill("12345");
  await page.getByRole("button", { name: "인증하기" }).click();
  await page.getByPlaceholder("비밀번호", { exact: true }).fill("Aa1!aaaa");
  await page.getByPlaceholder("비밀번호 확인").fill("Aa1!aaaa");
  await page.getByRole("button", { name: "회원가입 완료" }).click();

  await expect(page.getByTestId("auth-complete-check-icon")).toBeVisible();
  await expect(page.getByRole("heading", { name: "회원가입 완료" })).toBeVisible();
  await expect(
    page.getByText("로그인하여 미팅플로우를 이용하실 수 있습니다."),
  ).toBeVisible();
  await expect(
    page.getByRole("button", { name: "회의록 서비스 바로가기" }),
  ).toBeVisible();
  await assertNoHorizontalOverflow(page);
});

test("@auth-figma find id renders disabled form and Figma result card", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await mockFindIdSuccess(page);

  await page.goto("/find-id");

  await expect(page.getByRole("button", { name: "확인" })).toBeDisabled();
  await page.getByPlaceholder("이메일").fill("tester@example.com");
  await page.getByPlaceholder("휴대폰 번호").fill("010-1234-5678");
  await page.getByRole("button", { name: "확인" }).click();

  await expect(page.getByTestId("auth-result-card")).toContainText(
    "ab***4@naver.com",
  );
  await assertNoHorizontalOverflow(page);
});

test("@auth-figma password routes keep compact mobile input layout", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });

  await page.goto("/find-password");
  await expect(page.getByPlaceholder("이메일")).toBeVisible();
  await expect(
    page.getByRole("button", { name: "재설정 링크 보내기" }),
  ).toBeVisible();
  await assertNoHorizontalOverflow(page);

  await page.goto("/reset-password?token=test-token");
  await expect(page.getByPlaceholder("새 비밀번호")).toBeVisible();
  await expect(page.getByPlaceholder("비밀번호 확인")).toBeVisible();
  await assertNoHorizontalOverflow(page);
});
