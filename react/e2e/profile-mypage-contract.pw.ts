import { expect, test, Page, Route } from "@playwright/test";

let profileUpdateRequests: Array<Record<string, unknown>> = [];
let passwordChangeRequests: Array<Record<string, unknown>> = [];
let deleteAccountRequests: Array<Record<string, unknown>> = [];
let logoutRequestCount = 0;
let supportInquiries: SupportInquiryFixture[] = [];
let nextSupportInquiryId = 1000;

interface SupportInquiryFixture {
  id: number;
  title: string;
  content: string;
  createdAt: string;
  status: "PENDING" | "ANSWERED";
  answer: string | null;
}

function createSupportInquiryFixtures(): SupportInquiryFixture[] {
  return [
    {
      id: 101,
      title: "결제 내역 확인 요청",
      content: "결제 내역을 확인하고 싶습니다.",
      createdAt: "2026-12-12T10:00:00",
      status: "PENDING",
      answer: null,
    },
    {
      id: 102,
      title: "회의록 다운로드 문의",
      content: "회의록 다운로드가 되지 않습니다.",
      createdAt: "2026-12-12T09:00:00",
      status: "ANSWERED",
      answer: "답변 내용입니다. 답변 내용입니다.",
    },
    {
      id: 103,
      title: "템플릿 수정 문의",
      content: "템플릿 수정 방법이 궁금합니다.",
      createdAt: "2026-12-12T08:00:00",
      status: "ANSWERED",
      answer: "템플릿 화면에서 수정할 수 있습니다.",
    },
    {
      id: 104,
      title: "음성 업로드 문의",
      content: "음성 파일 업로드 제한이 궁금합니다.",
      createdAt: "2026-12-12T07:00:00",
      status: "ANSWERED",
      answer: "업로드 가능한 형식을 확인해주세요.",
    },
  ];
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
        name: "홍길동",
        email: "abc@naver.com",
      }),
    );
  });
}

async function mockProfileApis(page: Page): Promise<void> {
  await page.route("**/api/v1/**", async (route: Route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;

    if (path.endsWith("/auth/logout") && route.request().method() === "POST") {
      logoutRequestCount += 1;
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: null,
        }),
      });
      return;
    }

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

    if (path.endsWith("/users/me") && route.request().method() === "PATCH") {
      const requestBody = route.request().postDataJSON() as Record<string, unknown>;
      profileUpdateRequests.push(requestBody);

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 9,
            username: requestBody.username ?? "홍길동",
            email: "abc@naver.com",
            phoneNumber: requestBody.phoneNumber ?? "010-1234-5678",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/users/password/change") && route.request().method() === "POST") {
      const requestBody = route.request().postDataJSON() as Record<string, unknown>;
      passwordChangeRequests.push(requestBody);

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: null,
        }),
      });
      return;
    }

    if (path.endsWith("/users/account/delete") && route.request().method() === "POST") {
      const requestBody = route.request().postDataJSON() as Record<string, unknown>;
      deleteAccountRequests.push(requestBody);

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: null,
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
            creditBalance: 272,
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
            totalUsedMinutes: 0,
            totalMeetingCount: 0,
            activeDepartmentCount: 0,
            totalAudioStorageBytes: Math.round(0.86 * 1024 ** 3),
            storedDocumentCount: 0,
          },
        }),
      });
      return;
    }

    if (path.endsWith("/support-inquiries") && route.request().method() === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: supportInquiries.length,
            next: null,
            previous: null,
            results: supportInquiries,
          },
        }),
      });
      return;
    }

    if (path.endsWith("/support-inquiries") && route.request().method() === "POST") {
      const requestBody = route.request().postDataJSON() as { title: string; content: string };
      const createdInquiry: SupportInquiryFixture = {
        id: nextSupportInquiryId,
        title: requestBody.title,
        content: requestBody.content,
        createdAt: "2026-12-13T10:00:00",
        status: "PENDING",
        answer: null,
      };

      nextSupportInquiryId += 1;
      supportInquiries = [createdInquiry, ...supportInquiries];

      await route.fulfill({
        status: 201,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: createdInquiry,
        }),
      });
      return;
    }

    const supportInquiryDetailMatch = path.match(/\/support-inquiries\/(\d+)$/);
    if (supportInquiryDetailMatch && route.request().method() === "GET") {
      const inquiryId = Number(supportInquiryDetailMatch[1]);
      const inquiry = supportInquiries.find((item) => item.id === inquiryId);

      if (!inquiry) {
        await route.fulfill({
          status: 404,
          contentType: "application/json",
          body: JSON.stringify({
            errorCode: "SUPPORT_INQUIRY_NOT_FOUND",
            errorMessage: "문의를 찾을 수 없습니다.",
            body: null,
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
          body: inquiry,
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
          body: { results: [], count: 0 },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: { results: [], count: 0 },
        }),
      });
      return;
    }

    if (path.endsWith("/template-categories")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: { results: [], count: 0 },
        }),
      });
      return;
    }

    if (path.endsWith("/sessions/recovery")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: [],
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

test.beforeEach(async ({ page }) => {
  profileUpdateRequests = [];
  passwordChangeRequests = [];
  deleteAccountRequests = [];
  logoutRequestCount = 0;
  supportInquiries = createSupportInquiryFixtures();
  nextSupportInquiryId = 1000;
  await seedAuth(page);
  await mockProfileApis(page);
});

test("profile route renders the redesigned my page", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 851 });
  await page.goto("/profile");

  await expect(page.getByRole("heading", { name: "마이페이지" })).toBeVisible();
  await expect(page.getByRole("button", { name: "뒤로가기" })).toBeVisible();
  await expect(page.getByText("홍길동")).toBeVisible();
  await expect(page.getByText("abc@naver.com")).toBeVisible();
  await expect(page.getByRole("link", { name: "내 정보 관리" })).toBeVisible();
  await expect(page.getByText("스타터 패키지 (기본 무료 이용)")).toBeVisible();
  await expect(page.getByText("4시간 32분")).toBeVisible();
  await expect(page.getByText("0.86GB")).toBeVisible();
  await expect(page.getByRole("link", { name: "충전하기" })).toBeVisible();

  for (const label of ["데이터 사용량", "이용 확인 및 충전", "회의 양식 만들기", "공지 사항", "1:1 문의", "회의 에러 복구"]) {
    await expect(page.getByRole("link", { name: label })).toBeVisible();
  }

  await expect(page.getByRole("link", { name: "마이" })).toBeVisible();
});

test("profile route uses the shared desktop content width", async ({ page }) => {
  await page.setViewportSize({ width: 1440, height: 810 });
  await page.goto("/profile");

  const contentBox = await page.getByTestId("profile-page-content").boundingBox();

  if (!contentBox) {
    throw new Error("missing profile page content box");
  }

  expect(contentBox.width).toBeLessThanOrEqual(896);
  expect(Math.abs(contentBox.x - (1440 - contentBox.width) / 2)).toBeLessThanOrEqual(2);

  const profileCardBox = await page
    .getByTestId("profile-page-content")
    .locator("> section")
    .boundingBox();
  const menuBox = await page.getByRole("navigation", { name: "마이페이지 메뉴" }).boundingBox();
  const logoutButtonBox = await page.getByRole("button", { name: "로그아웃" }).boundingBox();

  if (!profileCardBox || !menuBox || !logoutButtonBox) {
    throw new Error("missing profile desktop content block box");
  }

  for (const blockBox of [profileCardBox, menuBox, logoutButtonBox]) {
    expect(blockBox.width).toBeGreaterThan(600);
    expect(blockBox.width).toBeLessThanOrEqual(contentBox.width);
    expect(Math.abs(blockBox.x - profileCardBox.x)).toBeLessThanOrEqual(2);
  }
});

test("profile menu items navigate to their mapped routes", async ({ page }) => {
  const targets: Array<{ name: string; path: string }> = [
    { name: "내 정보 관리", path: "/profile/info" },
    { name: "데이터 사용량", path: "/storage" },
    { name: "이용 확인 및 충전", path: "/credit" },
    { name: "충전하기", path: "/credit/purchase" },
    { name: "회의 양식 만들기", path: "/templates/new" },
    { name: "공지 사항", path: "/notice" },
    { name: "1:1 문의", path: "/support" },
    { name: "회의 에러 복구", path: "/meeting/recovery" },
  ];

  for (const target of targets) {
    await page.goto("/profile");
    await page.getByRole("link", { name: target.name }).click();
    await expect(page).toHaveURL(new RegExp(`${target.path}$`));
    await expect(page.getByTestId("bottom-navigation")).toHaveCount(
      target.path === "/credit/purchase" || target.path === "/templates/new" ? 0 : 1,
    );
  }
});

test("profile logout button opens confirmation modal before logging out", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto("/profile");

  await page.getByRole("button", { name: "로그아웃" }).click();

  const logoutDialog = page.getByRole("dialog", { name: "로그아웃" });
  await expect(logoutDialog).toBeVisible();
  await expect(logoutDialog).toHaveCSS("border-radius", "16px");
  await expect(logoutDialog.getByText("로그아웃 하시겠습니까?")).toBeVisible();
  await expect(logoutDialog.getByRole("button", { name: "취소" })).toBeVisible();
  await expect(logoutDialog.getByRole("button", { name: "로그아웃" })).toBeVisible();

  const logoutDialogBox = await logoutDialog.boundingBox();
  expect(Math.round(logoutDialogBox?.width ?? 0)).toBe(328);

  await logoutDialog.getByRole("button", { name: "취소" }).click();
  await expect(logoutDialog).toHaveCount(0);
  expect(logoutRequestCount).toBe(0);

  await page.getByRole("button", { name: "로그아웃" }).click();
  await page
    .getByRole("dialog", { name: "로그아웃" })
    .getByRole("button", { name: "로그아웃" })
    .click();

  await expect.poll(() => logoutRequestCount).toBe(1);
  await expect(page).toHaveURL(/\/login$/);
});

test("profile info route renders the redesigned account management screen", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto("/profile");
  await page.getByRole("link", { name: "내 정보 관리" }).click();
  await expect(page).toHaveURL(/\/profile\/info$/);

  await expect(page.getByRole("heading", { name: "내 정보 관리" })).toBeVisible();
  await expect(page.getByRole("button", { name: "뒤로가기" })).toBeVisible();
  await expect(page.getByLabel("이름")).toHaveValue("홍길동");
  await expect(page.getByLabel("이메일")).toHaveValue("abc@naver.com");
  await expect(page.getByLabel("전화번호")).toHaveValue("010-1234-5678");
  await expect(page.getByLabel("이메일")).toHaveAttribute("readonly", "");
  await expect(page.getByLabel("이메일")).toHaveCSS("background-color", "rgb(248, 250, 252)");
  await expect(page.getByRole("button", { name: "비밀번호 변경" })).toBeVisible();
  await expect(page.getByRole("button", { name: "저장" })).toBeVisible();
  await expect(page.getByRole("button", { name: "회원 탈퇴" })).toBeVisible();
  await expect(page.getByText("정책 문서")).toBeVisible();
  await expect(page.getByText("개인정보처리방침")).toBeVisible();
  await expect(page.getByText("마케팅정보수신")).toBeVisible();
  await expect(page.getByTestId("bottom-navigation")).toBeVisible();

  await page.getByRole("button", { name: "뒤로가기" }).click();
  await expect(page).toHaveURL(/\/profile$/);
});

test("profile info route saves changed profile using the existing API shape", async ({ page }) => {
  await page.goto("/profile/info");

  await page.getByLabel("이름").fill("김철수");
  await page.getByLabel("전화번호").fill("010-9999-8888");
  await page.getByRole("button", { name: "저장" }).click();

  await expect.poll(() => profileUpdateRequests).toEqual([
    {
      username: "김철수",
      phoneNumber: "010-9999-8888",
    },
  ]);
  const saveDialog = page.getByRole("dialog", { name: "저장 완료" });
  await expect(saveDialog).toBeVisible();
  await expect(saveDialog).toHaveCSS("border-radius", "16px");
  await expect(saveDialog.getByText("프로필이 성공적으로 저장되었습니다.")).toBeVisible();
  await expect(saveDialog.getByRole("button", { name: "확인" })).toBeVisible();
  const saveDialogBox = await saveDialog.boundingBox();
  expect(Math.round(saveDialogBox?.width ?? 0)).toBe(328);
});

test("profile password modal matches design states and keeps request shape", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto("/profile/info");

  await page.getByRole("button", { name: "비밀번호 변경" }).click();

  const passwordDialog = page.getByRole("dialog", { name: "비밀번호 변경" });
  await expect(passwordDialog).toBeVisible();
  await expect(passwordDialog).toHaveCSS("border-radius", "16px");
  await expect(passwordDialog.getByRole("button", { name: "비밀번호 변경 모달 닫기" })).toBeVisible();
  await expect(passwordDialog.getByLabel("현재 비밀번호")).toBeVisible();
  await expect(passwordDialog.getByLabel("새 비밀번호", { exact: true })).toBeVisible();
  await expect(passwordDialog.getByLabel("새 비밀번호 확인")).toBeVisible();

  const submitButton = passwordDialog.getByRole("button", { name: "변경 완료" });
  await expect(submitButton).toBeDisabled();
  await expect(submitButton).toHaveCSS("background-color", "rgb(238, 242, 246)");

  await passwordDialog.getByLabel("현재 비밀번호").fill("current-password");
  await passwordDialog.getByLabel("새 비밀번호", { exact: true }).fill("new-password");
  await passwordDialog.getByLabel("새 비밀번호 확인").fill("new-password");
  await expect(submitButton).toBeEnabled();
  await expect(submitButton).toHaveCSS("background-color", "rgb(43, 127, 255)");
  await submitButton.click();

  await expect.poll(() => passwordChangeRequests).toEqual([
    {
      currentPassword: "current-password",
      newPassword: "new-password",
    },
  ]);
  await expect(page.getByRole("dialog", { name: "변경 완료" })).toBeVisible();
});

test("profile delete account modal matches design states and keeps request shape", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto("/profile/info");

  await page.getByRole("button", { name: "회원 탈퇴" }).click();

  const deleteDialog = page.getByRole("dialog", { name: "회원 탈퇴" });
  await expect(deleteDialog).toBeVisible();
  await expect(deleteDialog).toHaveCSS("border-radius", "16px");
  await expect(deleteDialog.getByRole("button", { name: "회원 탈퇴 모달 닫기" })).toBeVisible();
  await expect(deleteDialog.getByText("계정을 삭제하면 모든 데이터가 영구적으로 삭제됩니다.")).toBeVisible();
  await expect(deleteDialog.getByLabel("비밀번호")).toBeVisible();

  const inputCompleteButton = deleteDialog.getByRole("button", { name: "입력 완료" });
  await expect(inputCompleteButton).toBeDisabled();
  await expect(inputCompleteButton).toHaveCSS("background-color", "rgb(238, 242, 246)");

  await deleteDialog.getByLabel("비밀번호").fill("delete-password");
  await expect(inputCompleteButton).toBeEnabled();
  await expect(inputCompleteButton).toHaveCSS("background-color", "rgb(240, 68, 56)");
  await inputCompleteButton.click();

  const finalDialog = page.getByRole("dialog", { name: "정말 탈퇴하시겠습니까?" });
  await expect(finalDialog).toBeVisible();
  await expect(finalDialog.getByText("탈퇴 시 모든 데이터는 복구할 수 없습니다.")).toBeVisible();
  await expect(finalDialog.getByRole("button", { name: "취소" })).toBeVisible();
  await finalDialog.getByRole("button", { name: "탈퇴 확인" }).click();

  await expect.poll(() => deleteAccountRequests).toEqual([
    {
      currentPassword: "delete-password",
    },
  ]);
  await expect(page.getByRole("dialog", { name: "탈퇴 완료" })).toBeVisible();
});

test("support route renders protected inquiry list, detail, and create flow", async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await page.goto("/support");

  await expect(page.getByRole("heading", { name: "1:1 문의" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "나의 문의" })).toBeVisible();
  await expect(page.getByRole("button", { name: "1:1 문의하기" })).toBeVisible();
  await expect(page.getByText("답변 대기")).toHaveCount(1);
  await expect(page.getByText("답변 완료")).toHaveCount(3);
  await expect(page.getByText("2026-12-12")).toHaveCount(4);
  await expect(page.getByTestId("bottom-navigation")).toBeVisible();

  await page.goto("/support/101");
  await expect(page.getByRole("heading", { name: "1:1 문의 상세" })).toBeVisible();
  await expect(page.getByText("답변이 등록되지 않았습니다.")).toBeVisible();
  await expect(page.getByTestId("bottom-navigation")).toBeVisible();
  await page.getByRole("button", { name: "목록으로" }).click();
  await expect(page).toHaveURL(/\/support$/);

  await page.goto("/support/102");
  await expect(page.getByText("답변 내용입니다. 답변 내용입니다.")).toBeVisible();

  await page.goto("/support/new");
  await expect(page.getByRole("heading", { name: "1:1 문의하기" })).toBeVisible();
  await expect(page.getByLabel("문의 제목")).toBeVisible();
  await expect(page.getByLabel("문의 내용")).toBeVisible();
  await expect(page.getByTestId("bottom-navigation")).toHaveCount(0);

  const dialogPromise = page.waitForEvent("dialog");
  const emptySubmitPromise = page.getByRole("button", { name: "등록" }).click();
  const dialog = await dialogPromise;
  expect(dialog.message()).toBe("문의 제목과 문의 내용을 입력해주세요.");
  await dialog.accept();
  await emptySubmitPromise;

  await page.getByLabel("문의 제목").fill("새 문의 제목");
  await page.getByLabel("문의 내용").fill("새 문의 내용입니다.");
  await page.getByRole("button", { name: "등록" }).click();
  await expect(page).toHaveURL(/\/support\/\d+$/);
  await expect(page.getByTestId("bottom-navigation")).toBeVisible();
  await expect(page.getByText("새 문의 제목")).toBeVisible();
  await expect(page.getByText("새 문의 내용입니다.")).toBeVisible();
  await expect(page.getByText("답변이 등록되지 않았습니다.")).toBeVisible();

  await page.reload();
  await expect(page.getByText("새 문의 제목")).toBeVisible();
  await page.getByRole("button", { name: "목록으로" }).click();
  await expect(page.getByRole("button", { name: /새 문의 제목/ })).toBeVisible();

  for (const viewport of [
    { width: 375, height: 812 },
    { width: 1440, height: 810 },
  ]) {
    await page.setViewportSize(viewport);
    await page.goto("/support");

    const headerBox = await page.locator("header").boundingBox();
    expect(headerBox?.x).toBe(0);
    expect(headerBox?.width).toBe(viewport.width);

    const contentBox = await page.getByTestId("support-list-content").boundingBox();

    if (!contentBox) {
      throw new Error("missing support list content box");
    }

    expect(contentBox.width).toBeLessThanOrEqual(viewport.width >= 1440 ? 896 : 360);
    expect(Math.abs(contentBox.x - (viewport.width - contentBox.width) / 2)).toBeLessThanOrEqual(2);
  }

  await page.goto("/profile");
  await page.getByRole("link", { name: "1:1 문의" }).click();
  await expect(page).toHaveURL(/\/support$/);
  await page.getByRole("button", { name: "뒤로가기" }).click();
  await expect(page).toHaveURL(/\/profile$/);
});
