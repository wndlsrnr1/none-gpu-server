import { test, expect, Page, Route } from "@playwright/test";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

const readSource = (relativePath: string): string =>
  readFileSync(join(reactRoot, relativePath), "utf8");

const templateId = "14";

const profileEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: {
    id: 9,
    username: "가시성 테스터",
    email: "visibility@test.dev",
    phoneNumber: "010-1111-2222",
  },
};

const walletEnvelope = {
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
};

const templateBody = {
  id: Number(templateId),
  companyId: 1,
  departmentId: 1,
  departmentName: "개발팀",
  name: "테스트 회의",
  description: "개발 주인국",
  logPosition: "TOP_LEFT",
  emailRecipients: ["user@example.com"],
  orders: ["참석자", "주요요약", "결정사항", "향후일정", "회의내용", "비고"],
  logoFileUrl: "/media/companies/1/templates/14/logos/MEFL_LOGO.png",
  isDefault: true,
  useMeetingOverview: false,
  useMeetingContent: false,
  useAuthor: true,
  useParticipants: false,
  useTitle: true,
  useSummary: false,
  useDecisions: false,
  useFutureSchedule: false,
  useRemarks: true,
  useMeetingDate: true,
  fieldsSchemaJson: [],
  createdAt: "2026-02-27T16:16:13.628655",
  updatedAt: "2026-03-05T06:48:34.066105",
};

const templatesEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: {
    count: 1,
    next: null,
    previous: null,
    results: [templateBody],
  },
};

const templateEnvelope = {
  errorCode: null,
  errorMessage: null,
  body: templateBody,
};

async function mockApi(page: Page): Promise<void> {
  await page.route("**/api/v1/**", async (route: Route) => {
    const url = new URL(route.request().url());
    const path = url.pathname;
    const method = route.request().method();

    if (method !== "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({ errorCode: null, errorMessage: null, body: {} }),
      });
      return;
    }

    if (path.endsWith("/users/me/profile")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(profileEnvelope),
      });
      return;
    }

    if (path.endsWith("/wallet")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(walletEnvelope),
      });
      return;
    }

    if (path.endsWith(`/templates/${templateId}`)) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(templateEnvelope),
      });
      return;
    }

    if (path.endsWith("/templates")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(templatesEnvelope),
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

async function seedAuth(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "test-access-token");
    localStorage.setItem("refreshToken", "test-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "9",
        name: "가시성 테스터",
        email: "visibility@test.dev",
      }),
    );
  });
}

test("@template-visibility source contract: preview visibility ignores orders and update invalidates detail query", async () => {
  const templatePreview = readSource("pages/templates/components/TemplatePreview.tsx");
  const useTemplates = readSource("hooks/useTemplates.ts");

  expect(templatePreview).toContain("isVisibleSection");
  expect(templatePreview).toContain("resolveBaseVisibilityFlag");
  expect(templatePreview).toContain("template.useSummary ?");
  expect(templatePreview).toContain("template.useMeetingContent ?");
  expect(templatePreview).toContain("template.useParticipants ?");
  expect(templatePreview).toContain("template.useRemarks ?");

  expect(useTemplates).toContain('setQueryData(["template", variables.id], updatedTemplate)');
  expect(useTemplates).toContain('invalidateQueries({ queryKey: ["template", variables.id] })');
});

test("@template-visibility template detail hides unchecked base fields even when orders include them", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1400, height: 1200 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto(`/templates/${templateId}`);
  await expect(page.getByRole("heading", { name: "양식 상세 보기" })).toBeVisible();
  await expect(page.getByTestId("template-detail-summary-inner")).toContainText("테스트 회의");
  await expect(page.getByTestId("template-detail-summary-inner")).toContainText("미분류");
  await expect(page.getByTestId("template-detail-summary-inner")).toContainText("기본 양식");
  await expect(page.getByRole("button", { name: "양식 수정" })).toBeVisible();
  await expect(page.getByTestId("meeting-paper-pages")).toBeVisible();

  await expect(page.locator('[data-testid="meeting-paper-section-participants"]')).toHaveCount(0);
  await expect(page.locator('[data-testid="meeting-paper-section-summary"]')).toHaveCount(0);
  await expect(page.locator('[data-testid="meeting-paper-section-decisions"]')).toHaveCount(0);
  await expect(page.locator('[data-testid="meeting-paper-section-schedules"]')).toHaveCount(0);
  await expect(page.locator('[data-testid="meeting-paper-section-meetingContent"]')).toHaveCount(0);

  await expect(page.locator("text=회의 일시").first()).toBeVisible();
  await expect(page.locator("text=작성자").first()).toBeVisible();
  await expect(page.locator('[data-testid="meeting-paper-section-remarks"]')).toBeVisible();
});
