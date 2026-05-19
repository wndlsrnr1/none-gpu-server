import { expect, Page, Route, test } from "@playwright/test";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

const readSource = (relativePath: string): string =>
  readFileSync(join(reactRoot, relativePath), "utf8");

const recoverySessions = [
  {
    sessionId: 465,
    recoveryState: "RECOVERABLE",
    hasStreamSource: true,
    hasUploadedFile: false,
    hasMinutes: false,
    latestAsyncJobStatus: "FAILED",
    recordingStartedAt: "2026-04-30T19:23:00",
    durationSec: 300,
    canResume: true,
    canConvert: true,
    userMessage: "이어 녹음 또는 변환 복구 가능.",
  },
  {
    sessionId: 466,
    recoveryState: "RECOVERABLE",
    hasStreamSource: true,
    hasUploadedFile: false,
    hasMinutes: false,
    latestAsyncJobStatus: "FAILED",
    recordingStartedAt: "2026-04-30T19:23:00",
    durationSec: 360,
    canResume: true,
    canConvert: true,
    userMessage: "이어 녹음 또는 변환 복구 가능.",
  },
  {
    sessionId: 467,
    recoveryState: "IN_PROGRESS",
    hasStreamSource: false,
    hasUploadedFile: true,
    hasMinutes: false,
    latestAsyncJobStatus: "RUNNING",
    recordingStartedAt: "2026-04-30T19:23:00",
    durationSec: 420,
    canResume: false,
    canConvert: false,
    userMessage: "변환 진행 중이라 잠시 기다려야 함.",
  },
];

async function seedAuth(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "recovery-page-token");
    localStorage.setItem("refreshToken", "recovery-page-refresh");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "42",
        name: "복구 화면 테스터",
        email: "recovery@test.dev",
      }),
    );
  });
}

async function mockRecoveryApis(
  page: Page,
  sessions: typeof recoverySessions,
  prepareRequests: number[] = [],
): Promise<void> {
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
            id: 42,
            username: "복구 화면 테스터",
            email: "recovery@test.dev",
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
            count: 0,
            next: null,
            previous: null,
            results: [],
          },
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
          body: { sessions },
        }),
      });
      return;
    }

    if (path.endsWith("/sessions/465/recovery/prepare")) {
      prepareRequests.push(465);
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            sessionId: 465,
            preparedRecoveryFileId: 9001,
            sourceType: "STREAM",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/sessions/recording/start")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            sessionId: 465,
            backupWsUrl: "ws://127.0.0.1/ws/recording-backup/465",
            recoveryMode: true,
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

test.beforeEach(async ({ page }) => {
  await seedAuth(page);
});

test("@recovery-page source contract follows copied mobile design", async () => {
  const recoveryPage = readSource("pages/meeting/recovery/RecoveryPage.tsx");
  const appPageLayout = readSource("components/layout/AppPageLayout.tsx");

  expect(recoveryPage).toContain("AppPageShell");
  expect(recoveryPage).toContain("AppPageHeader");
  expect(recoveryPage).toContain("AppPageContent");
  expect(recoveryPage).not.toContain("import { AppPageContent, Header }");
  expect(recoveryPage).not.toContain("<Header");
  expect(recoveryPage).not.toContain("sourceLabel");
  expect(recoveryPage).not.toContain("latestAsyncJobStatus");
  expect(recoveryPage).not.toContain("durationSec");
  expect(recoveryPage).toContain("회의 에러 복구");
  expect(recoveryPage).toContain("이전에 녹음된 파일이 남아 있습니다.");
  expect(recoveryPage).toContain("이어서 녹음하거나 복구할 수 있습니다.");
  expect(recoveryPage).toContain("내역이 없습니다");
  expect(recoveryPage).toContain("복구 가능");
  expect(recoveryPage).toContain("진행 중");
  expect(recoveryPage).toContain("이어 녹음");
  expect(recoveryPage).toContain("변환 복구");
  expect(recoveryPage).toContain("#F8FAFC");
  expect(recoveryPage).toContain("#2B7FFF");
  expect(recoveryPage).toContain("#EAF2FF");
  expect(recoveryPage).toContain("#DCFAE6");
  expect(recoveryPage).toContain("tracking-[-0.02em]");
  expect(recoveryPage).toContain("rounded-[0.75rem]");
  expect(recoveryPage).toContain("h-[2.125rem]");
  expect(recoveryPage).not.toContain("max-w-[22.5rem]");
  expect(recoveryPage).not.toMatch(/(?<!shadow-)\[[^\]]*(?:[2-9]|\d{2,})px[^\]]*\]/);
  expect(appPageLayout).toContain("max-w-[var(--app-content-max)]");
  expect(appPageLayout).toContain("px-[var(--app-page-padding)]");
});

test("recovery page renders the copied empty state", async ({ page }) => {
  await mockRecoveryApis(page, []);
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto("/meeting/recovery");

  await expect(page.getByRole("heading", { name: "회의 에러 복구" }).first()).toBeVisible();
  await expect(page.getByText("이전에 녹음된 파일이 남아 있습니다.")).toBeVisible();
  await expect(page.getByText("이어서 녹음하거나 복구할 수 있습니다.")).toBeVisible();
  await expect(page.getByText("내역이 없습니다")).toBeVisible();
  await expect(page.getByText("복구 가능한 세션이 없음")).toHaveCount(0);

  const emptyText = page.getByText("내역이 없습니다");
  await expect(emptyText).toHaveCSS("color", "rgb(154, 164, 178)");
  await expect(emptyText).toHaveCSS("font-size", "14px");
});

test("recovery page renders cards and keeps recovery actions", async ({ page }) => {
  const prepareRequests: number[] = [];
  await mockRecoveryApis(page, recoverySessions, prepareRequests);
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto("/meeting/recovery");

  await expect(page.getByText("복구 가능")).toHaveCount(2);
  await expect(page.getByText("진행 중")).toHaveCount(1);
  await expect(page.getByText("세션#465")).toBeVisible();
  await expect(page.getByText("세션#466")).toBeVisible();
  await expect(page.getByText("세션#467")).toBeVisible();
  await expect(page.getByText("2026-04-30 19:23 녹음됨")).toHaveCount(3);
  await expect(page.getByRole("button", { name: "이어 녹음" })).toHaveCount(3);
  await expect(page.getByRole("button", { name: "변환 복구" })).toHaveCount(3);
  await expect(page.getByText("이어 녹음 또는 변환 복구 가능.")).toHaveCount(0);
  await expect(page.getByText("최근 작업 상태")).toHaveCount(0);

  const resumeButtons = page.getByRole("button", { name: "이어 녹음" });
  await expect(resumeButtons.first()).toHaveCSS("background-color", "rgb(234, 242, 255)");
  await expect(resumeButtons.first()).toHaveCSS("color", "rgb(43, 127, 255)");
  await expect(page.getByRole("button", { name: "변환 복구" }).first()).toHaveCSS(
    "background-color",
    "rgb(43, 127, 255)",
  );
  await expect(resumeButtons.nth(2)).toBeDisabled();
  await expect(page.getByRole("button", { name: "변환 복구" }).nth(2)).toBeDisabled();

  await resumeButtons.first().click();
  await expect.poll(() => prepareRequests).toEqual([465]);
  await expect(page).toHaveURL(/\/recording$/);
});
