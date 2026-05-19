import { readFile } from "node:fs/promises";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { expect, Page, Route, test } from "@playwright/test";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

async function readSource(relativePath: string): Promise<string> {
  return readFile(join(reactRoot, relativePath), "utf8");
}

async function seedAuth(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "generating-progress-token");
    localStorage.setItem("refreshToken", "generating-progress-refresh");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "41",
        name: "진행 화면 테스터",
        email: "generating-progress@test.dev",
      }),
    );
  });
}

async function mockGeneratingApi(page: Page): Promise<void> {
  let statusCallCount = 0;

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
            id: 41,
            username: "진행 화면 테스터",
            email: "generating-progress@test.dev",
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
            creditBalance: 120,
            storageBytes: 0,
            storageExpiresAt: "2027-01-01T00:00:00.000Z",
          },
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

    if (path.endsWith("/templates")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: 1,
            next: null,
            previous: null,
            results: [
              {
                id: 301,
                companyId: 1,
                categoryId: null,
                categoryName: null,
                departmentName: "QA",
                name: "기본 템플릿",
                description: "기본 회의록",
                logPosition: "TOP_LEFT",
                emailRecipients: [],
                orders: [],
                logoFileUrl: null,
                isDefault: true,
                useMeetingOverview: false,
                useMeetingContent: true,
                useAuthor: true,
                useParticipants: true,
                useTitle: true,
                useSummary: true,
                useDecisions: false,
                useFutureSchedule: false,
                useMeetingDate: true,
                fieldsSchemaJson: [],
                createdAt: "2026-04-01T09:00:00",
                updatedAt: "2026-04-01T09:00:00",
              },
            ],
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes/async/upload")) {
      await route.fulfill({
        status: 202,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            jobId: "777",
            sessionId: "1414",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes/async/status/777")) {
      statusCallCount += 1;
      const status =
        statusCallCount <= 2
          ? {
              status: "RUNNING",
              sttStatus: "RUNNING",
              minutesStatus: "PENDING",
              stage: "STT_IN_PROGRESS",
              progressStep: 2,
              emailStatus: "NOT_REQUESTED",
              minutesId: undefined,
            }
          : statusCallCount <= 3
            ? {
                status: "RUNNING",
                sttStatus: "SUCCEEDED",
                minutesStatus: "RUNNING",
                stage: "MINUTES_IN_PROGRESS",
                progressStep: 3,
                emailStatus: "NOT_REQUESTED",
                minutesId: undefined,
              }
            : statusCallCount <= 4
              ? {
                  status: "SUCCEEDED",
                  sttStatus: "SUCCEEDED",
                  minutesStatus: "SUCCEEDED",
                  stage: "EMAIL_IN_PROGRESS",
                  progressStep: 4,
                  emailStatus: "RUNNING",
                  minutesId: "987",
                }
              : {
                status: "SUCCEEDED",
                sttStatus: "SUCCEEDED",
                minutesStatus: "SUCCEEDED",
                stage: "COMPLETED",
                progressStep: 5,
                emailStatus: "SENT",
                emailRequestedCount: 2,
                emailSentCount: 2,
                emailFailedCount: 0,
                emailFailedRecipients: [],
                minutesId: "987",
              };

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            jobId: "777",
            sessionId: "1414",
            failedStage: null,
            errorMessage: null,
            ...status,
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes/987")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 987,
            sessionId: "1414",
            title: "변환 완료 회의",
            meetingAt: "2026-04-24T09:00:00",
            durationSec: 120,
            summary: "완료된 회의 요약",
            fullContent: "완료된 회의 내용",
            schedules: [],
            participants: [],
            templateName: "기본 템플릿",
            departmentName: "QA",
            author: "진행 화면 테스터",
            createdAt: "2026-04-24T09:00:00",
            updatedAt: "2026-04-24T09:00:00",
            emailRecipients: [],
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

    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({ errorCode: null, errorMessage: null, body: {} }),
    });
  });
}

async function readProgressSegment(page: Page, testId: string): Promise<string> {
  const segment = await page.getByTestId(testId).getAttribute("data-progress-segment");
  expect(segment).not.toBeNull();
  return segment ?? "";
}

test("@generating-progress source follows copied Figma processing design", async () => {
  const generatingPage = await readSource("pages/meeting/GeneratingPage.tsx");
  const bottomNavigationHiddenRoutes = await readSource(
    "components/navigation/bottomNavigationHiddenRoutes.json",
  );

  expect(generatingPage).toContain("회의 저장");
  expect(generatingPage).toContain("녹음된 회의를");
  expect(generatingPage).toContain("기록하고 있습니다.");
  expect(generatingPage).toContain("회의 오디오 업로드");
  expect(generatingPage).toContain("회의 오디오 텍스트 변환");
  expect(generatingPage).toContain("회의록 생성");
  expect(generatingPage).toContain("메일 발송");
  expect(generatingPage).toContain("완료");
  expect(generatingPage).toContain("#2B7FFF");
  expect(generatingPage).toContain("#17B26A");
  expect(generatingPage).toContain("#EEF2F6");
  expect(generatingPage).toContain("EMAIL_IN_PROGRESS");
  expect(generatingPage).toContain("PARTIAL_FAILED");
  expect(generatingPage).toContain("SKIPPED");
  expect(generatingPage).not.toContain("TODO: 메일 발송은 아직 실제 API가 연결되지 않은 mock 단계입니다");
  expect(generatingPage).not.toContain("mailMock");
  expect(generatingPage).toContain("AppPageShell");
  expect(generatingPage).toContain("AppPageHeader");
  expect(generatingPage).toContain("AppPageContent");
  expect(generatingPage).toContain("useLoopingStepProgress");
  expect(generatingPage).toContain("generating-step-progress");
  expect(generatingPage).toContain("data-progress-segment");
  expect(generatingPage).not.toContain("bg-brand-200/20");
  expect(generatingPage).not.toContain("오디오 파일 다운로드'}");
  expect(bottomNavigationHiddenRoutes).toContain('"path": "/meeting/generating"');
});

test("@generating-progress upload flow shows five-step API mail progress", async ({ page }) => {
  await seedAuth(page);
  await mockGeneratingApi(page);
  await page.setViewportSize({ width: 375, height: 812 });

  await page.goto("/main", { waitUntil: "domcontentloaded" });

  await page.locator('input[type="file"]').setInputFiles({
    name: "meeting.webm",
    mimeType: "audio/webm",
    buffer: Buffer.from("meeting audio"),
  });

  await expect(page).toHaveURL(/\/meeting\/template-selection$/);
  await expect(page.getByRole("button", { name: /선택한 양식으로 회의기록 생성/ })).toBeVisible();
  await page.getByRole("button", { name: /선택한 양식으로 회의기록 생성/ }).click();

  await expect(page).toHaveURL(/\/meeting\/generating$/);
  await expect(page.getByRole("heading", { name: /녹음된 회의를/ })).toBeVisible();
  await expect(page.getByTestId("generating-process-card")).toBeVisible();
  await expect(page.getByTestId("generating-step-1")).toContainText("완료");
  await expect(page.getByTestId("generating-step-2")).toContainText("처리중");
  await expect(page.getByTestId("generating-step-3")).toContainText("대기중");
  await expect(page.getByRole("navigation", { name: "하단 내비게이션" })).toHaveCount(0);

  const firstStep2Segment = await readProgressSegment(page, "generating-step-progress-2");
  await expect
    .poll(
      async () => readProgressSegment(page, "generating-step-progress-2"),
      { timeout: 2500, intervals: [250] },
    )
    .not.toBe(firstStep2Segment);

  await page.evaluate(() => {
    const typedWindow = window as Window & {
      __sawGeneratingMailProcessing?: boolean;
      __generatingMailObserver?: MutationObserver;
    };
    typedWindow.__sawGeneratingMailProcessing = false;
    typedWindow.__generatingMailObserver?.disconnect();

    const target = document.querySelector('[data-testid="generating-step-4"]');
    const detectMailProcessing = (): void => {
      if (target?.textContent?.includes("처리중")) {
        typedWindow.__sawGeneratingMailProcessing = true;
      }
    };

    detectMailProcessing();

    if (target) {
      const observer = new MutationObserver(detectMailProcessing);
      observer.observe(target, { childList: true, characterData: true, subtree: true });
      typedWindow.__generatingMailObserver = observer;
    }
  });

  await expect(page.getByTestId("generating-step-2")).toContainText("완료", { timeout: 5000 });
  await expect(page.getByTestId("generating-step-3")).toContainText("처리중", { timeout: 5000 });
  await expect(page.getByTestId("generating-step-progress-3")).toHaveAttribute("data-progress-segment", "1");
  await expect
    .poll(
      async () => readProgressSegment(page, "generating-step-progress-3"),
      { timeout: 2500, intervals: [250] },
    )
    .not.toBe("1");

  await page.waitForFunction(
    () => (window as Window & { __sawGeneratingMailProcessing?: boolean }).__sawGeneratingMailProcessing === true,
    undefined,
    { timeout: 8000 },
  );
  await expect(page).toHaveURL(/\/meeting\/preview$/, { timeout: 7000 });
});
