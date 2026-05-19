import { expect, test, Page, Route } from "@playwright/test";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

const readSource = (relativePath: string): string =>
  readFileSync(join(reactRoot, relativePath), "utf8");

async function seedAuth(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "test-access-token");
    localStorage.setItem("refreshToken", "test-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "9",
        name: "프롬프트 퇴역 테스터",
        email: "prompt-deprecation@test.dev",
      }),
    );
  });
}

async function mockMainApi(page: Page): Promise<void> {
  await page.route("**/api/v1/**", async (route: Route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;

    if (path.endsWith("/users/me/profile")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 9,
            username: "프롬프트 퇴역 테스터",
            email: "prompt-deprecation@test.dev",
            phoneNumber: "010-2222-3333",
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
            creditBalance: 1020,
            storageBytes: 123456,
            storageExpiresAt: "2027-01-01T00:00:00.000Z",
            createdAt: "2026-01-01T00:00:00.000Z",
            updatedAt: "2026-01-01T00:00:00.000Z",
          },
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
          body: {
            count: 1,
            results: [
              {
                id: "prompt-deprecation-meeting-1",
                sessionId: "prompt-deprecation-session-1",
                title: "프롬프트 퇴역 회귀 검증 회의",
                meetingAt: "2026-03-15T09:00:00",
                summary: "프롬프트 메뉴 제거",
                templateName: "기본 템플릿",
                author: "홍길동",
                departmentName: "QA",
                createdAt: "2026-03-15T09:00:00.000Z",
                updatedAt: "2026-03-15T09:00:00.000Z",
                logoFileUrl: null,
                logoPosition: "top-left",
                emailRecipients: ["prompt-deprecation@test.dev"],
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
      body: JSON.stringify({ errorCode: null, errorMessage: null, body: {} }),
    });
  });
}

test("@prompt-codex-deprecation source contract removes menu entry and deprecates prompts route", async () => {
  const floatingNavigation = readSource("components/navigation/FloatingNavigation.tsx");
  const appRoutes = readSource("routes/AppRoutes.tsx");

  expect(floatingNavigation).not.toContain('navigate("/prompts")');
  expect(floatingNavigation).not.toContain("프롬프트 관리");
  expect(floatingNavigation).not.toContain("NavIcons.Prompt");

  expect(appRoutes).toContain('path="/prompts"');
  expect(appRoutes).toContain('<Navigate to="/main" replace />');
  expect(appRoutes).toContain("deprecated");
});

test("@prompt-codex-deprecation direct prompts access redirects to main", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1280, height: 900 });
  await seedAuth(page);
  await mockMainApi(page);

  await page.goto("/prompts");

  await expect(page).toHaveURL(/\/main$/);
  await expect(page.getByTestId("main-page-shell")).toBeVisible();
});
