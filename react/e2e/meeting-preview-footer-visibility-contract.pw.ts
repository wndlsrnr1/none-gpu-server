import { test, expect, Page, Route } from "@playwright/test";

const previewTemplateId = "401";
const previewJobId = "preview-job-1";

async function seedAuth(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "test-access-token");
    localStorage.setItem("refreshToken", "test-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "9",
        name: "미리보기 계약 테스터",
        email: "preview-contract@test.dev",
      }),
    );
  });
}

async function mockPreviewFlowApi(
  page: Page,
): Promise<{ getMinutesDetailRequestCount: () => number }> {
  let minutesDetailRequestCount = 0;
  const templateBody = {
    id: Number(previewTemplateId),
    name: "하이이",
    description: "preview footer visibility contract",
    prompt: "",
    icon: "",
    isDefault: false,
    useMeetingDate: true,
    useAuthor: true,
    useMeetingOverview: true,
    useParticipants: true,
    useSummary: true,
    useMeetingContent: true,
    useDecisions: true,
    useFutureSchedule: true,
    fieldsSchemaJson: [],
    ordersJson: [
      "summary",
      "meetingcontent",
      "meetingoverview",
      "participants",
      "decisions",
      "futureschedule",
    ],
    createdAt: "2026-04-01T09:00:00.000Z",
    departmentName: "QA",
    logoPosition: "top-left",
  };

  await page.route("**/api/v1/**", async (route: Route) => {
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
            username: "미리보기 계약 테스터",
            email: "preview-contract@test.dev",
            phoneNumber: "010-1111-2222",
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
            creditBalance: 1000,
            storageBytes: 123456,
            storageExpiresAt: "2027-01-01T00:00:00.000Z",
            createdAt: "2026-01-01T00:00:00.000Z",
            updatedAt: "2026-01-01T00:00:00.000Z",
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
            count: 0,
            next: null,
            previous: null,
            results: [],
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes/minutes-preview-1") && method === "GET") {
      minutesDetailRequestCount += 1;

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: "minutes-preview-1",
            sessionId: "preview-session-1",
            title: "미리보기 디테일 동기화 계약 검증",
            meetingAt: "2026-04-06T09:00:00",
            summary: "모바일 preview footer 가시성 계약 검증용 요약입니다.",
            meetingOverview:
              "문서 미리보기와 확인 버튼이 함께 보이는지 검증합니다.",
            meetingContent:
              "회의 내용을 간단하게 채워서 A4 문서 프리뷰가 실제로 렌더링되도록 유지합니다.",
            sectionOrders: [
              "자유 양식",
              "participants",
              "summary",
              "decisions",
              "schedules",
              "기타",
            ],
            decisions: ["확인 버튼이 first fold 안에 보여야 함"],
            participants: ["미리보기 계약 테스터", "검증자"],
            schedules: [],
            customFields: {
              "자유 양식":
                "디테일 기준 커스텀 섹션이 preview 에도 그대로 노출되어야 합니다.",
              기타: "기타있음",
            },
            templateId: Number(previewTemplateId),
            templateName: templateBody.name,
            departmentName: "QA",
            author: "홍길동",
            logoPosition: "top-left",
            createdById: 9,
            createdAt: "2026-04-06T09:00:00.000Z",
            updatedAt: "2026-04-06T09:05:00.000Z",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/templates") && method === "GET") {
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
            results: [templateBody],
          },
        }),
      });
      return;
    }

    if (path.endsWith("/minutes/async/upload") && method === "POST") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            jobId: previewJobId,
          },
        }),
      });
      return;
    }

    if (path.endsWith(`/minutes/async/status/${previewJobId}`) && method === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            jobId: previewJobId,
            status: "SUCCEEDED",
            stage: "COMPLETED",
            minutesId: "minutes-preview-1",
            result: {
              summary:
                "모바일 preview footer 가시성 계약 검증용 요약입니다.",
              meetingOverview:
                "문서 미리보기와 확인 버튼이 함께 보이는지 검증합니다.",
              meetingContent:
                "회의 내용을 간단하게 채워서 A4 문서 프리뷰가 실제로 렌더링되도록 유지합니다.",
              sectionOrders: [
                "summary",
                "meetingContent",
                "meetingOverview",
                "participants",
                "decisions",
                "schedules",
              ],
              decisions: ["확인 버튼이 first fold 안에 보여야 함"],
              participants: ["미리보기 계약 테스터", "검증자"],
              schedules: [],
            },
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

  return {
    getMinutesDetailRequestCount: () => minutesDetailRequestCount,
  };
}

test.describe("meeting preview footer visibility", () => {
  test.use({
    viewport: {
      width: 353,
      height: 640,
    },
  });

  test("mobile generated detail keeps primary action fully visible in first fold", async ({
    page,
  }) => {
    await seedAuth(page);
    const api = await mockPreviewFlowApi(page);

    await page.goto("/main");

    await page.locator('input[type="file"]').setInputFiles({
      name: "preview-contract.webm",
      mimeType: "audio/webm",
      buffer: Buffer.from("preview-contract-audio"),
    });

    await page.waitForURL("**/meeting/template-selection");
    await page.getByRole("button", { name: "선택한 양식으로 회의기록 생성" }).click();
    await page.waitForURL("**/meeting/preview");

    await expect(page.getByRole("heading", { name: "AI Summary" })).toBeVisible();
    await expect(page.getByText("회의록이 생성되었습니다.")).toBeVisible();
    await expect(page.getByText("하이이")).toBeVisible();
    await expect(page.getByText("Custom")).toBeVisible();
    await expect(page.getByRole("button", { name: "회의록 수정" })).toBeVisible();

    const primaryActionButton = page.getByRole("button", { name: "확인" });
    await expect(primaryActionButton).toBeVisible();

    const confirmBox = await primaryActionButton.boundingBox();
    const viewport = page.viewportSize();

    expect(confirmBox).not.toBeNull();
    expect(viewport).not.toBeNull();

    if (!confirmBox || !viewport) {
      throw new Error("preview footer visibility measurement failed");
    }

    const bottomClearance = viewport.height - (confirmBox.y + confirmBox.height);

    expect(confirmBox.y).toBeGreaterThanOrEqual(0);
    expect(confirmBox.y + confirmBox.height).toBeLessThanOrEqual(viewport.height);
    expect(bottomClearance).toBeGreaterThanOrEqual(8);
    expect(api.getMinutesDetailRequestCount()).toBeGreaterThan(0);

    await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

    await primaryActionButton.click();
    await page.waitForURL("**/records");
  });

  test("preview renders custom sections from the saved minutes detail document", async ({
    page,
  }) => {
    await seedAuth(page);
    const api = await mockPreviewFlowApi(page);

    await page.goto("/main");

    await page.locator('input[type="file"]').setInputFiles({
      name: "preview-contract.webm",
      mimeType: "audio/webm",
      buffer: Buffer.from("preview-contract-audio"),
    });

    await page.waitForURL("**/meeting/template-selection");
    await page.getByRole("button", { name: "선택한 양식으로 회의기록 생성" }).click();
    await page.waitForURL("**/meeting/preview");

    await expect(
      page.locator('[data-testid="meeting-paper-section-자유 양식"]').first(),
    ).toBeVisible();
    await expect(
      page
        .locator('[data-testid="meeting-paper-section-자유 양식"]')
        .first()
        .getByText(
          "디테일 기준 커스텀 섹션이 preview 에도 그대로 노출되어야 합니다.",
        ),
    ).toBeVisible();
    await expect(
      page.locator('[data-testid="meeting-paper-section-기타"]').first(),
    ).toBeVisible();
    await expect(
      page
        .locator('[data-testid="meeting-paper-section-기타"]')
        .first()
        .getByText("기타있음"),
    ).toBeVisible();
    expect(api.getMinutesDetailRequestCount()).toBeGreaterThan(0);
  });
});
