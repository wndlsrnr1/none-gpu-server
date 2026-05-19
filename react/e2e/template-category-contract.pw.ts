import { test, expect, Page, Route } from "@playwright/test";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

const readSource = (relativePath: string): string =>
  readFileSync(join(reactRoot, relativePath), "utf8");

const categories = [
  {
    id: 101,
    companyId: 1,
    name: "마플회의록",
    createdAt: "2026-04-22T09:00:00",
    updatedAt: "2026-04-22T09:00:00",
  },
  {
    id: 102,
    companyId: 1,
    name: "사업제안",
    createdAt: "2026-04-22T09:00:00",
    updatedAt: "2026-04-22T09:00:00",
  },
];

const templateBodies = [
  {
    id: 301,
    companyId: 1,
    departmentName: "마케팅",
    name: "마케팅 회의",
    description: "마케팅 주간 회의",
    categoryId: 101,
    categoryName: "마플회의록",
    logPosition: "TOP_LEFT",
    emailRecipients: [],
    orders: ["참석자", "주요요약"],
    logoFileUrl: null,
    isDefault: false,
    useMeetingOverview: false,
    useMeetingContent: false,
    useAuthor: true,
    useParticipants: true,
    useTitle: true,
    useSummary: true,
    useDecisions: false,
    useFutureSchedule: false,
    useMeetingDate: true,
    fieldsSchemaJson: [],
    createdAt: "2026-04-22T09:00:00",
    updatedAt: "2026-04-22T09:00:00",
  },
  {
    id: 302,
    companyId: 1,
    departmentName: "영업",
    name: "영업 회의",
    description: "영업 제안 회의",
    categoryId: 102,
    categoryName: "사업제안",
    logPosition: "TOP_LEFT",
    emailRecipients: [],
    orders: ["참석자", "주요요약"],
    logoFileUrl: null,
    isDefault: false,
    useMeetingOverview: false,
    useMeetingContent: false,
    useAuthor: true,
    useParticipants: true,
    useTitle: true,
    useSummary: true,
    useDecisions: false,
    useFutureSchedule: false,
    useMeetingDate: true,
    fieldsSchemaJson: [],
    createdAt: "2026-04-22T09:00:00",
    updatedAt: "2026-04-22T09:00:00",
  },
  {
    id: 303,
    companyId: 1,
    departmentName: "운영",
    name: "미분류 회의",
    description: "카테고리 없는 회의",
    categoryId: null,
    categoryName: null,
    logPosition: "TOP_LEFT",
    emailRecipients: [],
    orders: ["참석자", "주요요약"],
    logoFileUrl: null,
    isDefault: false,
    useMeetingOverview: false,
    useMeetingContent: false,
    useAuthor: true,
    useParticipants: true,
    useTitle: true,
    useSummary: true,
    useDecisions: false,
    useFutureSchedule: false,
    useMeetingDate: true,
    fieldsSchemaJson: [],
    createdAt: "2026-04-22T09:00:00",
    updatedAt: "2026-04-22T09:00:00",
  },
  ...Array.from({ length: 8 }).map((_, index) => {
    const templateNumber = index + 4;
    return {
      id: 300 + templateNumber,
      companyId: 1,
      departmentName: "운영",
      name: `운영 회의 ${templateNumber}`,
      description: `운영 회의 ${templateNumber} 설명`,
      categoryId: null,
      categoryName: null,
      logPosition: "TOP_LEFT",
      emailRecipients: [],
      orders: ["참석자", "주요요약"],
      logoFileUrl: null,
      isDefault: false,
      useMeetingOverview: false,
      useMeetingContent: false,
      useAuthor: true,
      useParticipants: true,
      useTitle: true,
      useSummary: true,
      useDecisions: false,
      useFutureSchedule: false,
      useMeetingDate: true,
      fieldsSchemaJson: [],
      createdAt: "2026-04-22T09:00:00",
      updatedAt: "2026-04-22T09:00:00",
    };
  }),
];

interface TemplateListRequestLog {
  page: string | null;
  size: string | null;
  sort: string | null;
}

interface TemplateCategoryMutationLog {
  categoryCreateBodies: unknown[];
  categoryUpdateBodies?: unknown[];
  categoryDeleteIds?: number[];
  templateCreateBodies: string[];
  templateUpdateBodies: string[];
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
        name: "카테고리 테스터",
        email: "category@test.dev",
      }),
    );
  });
}

async function mockApi(
  page: Page,
  templateRequests: TemplateListRequestLog[] = [],
  initialTemplates = templateBodies,
  mutationLog?: TemplateCategoryMutationLog,
): Promise<void> {
  let categoryResults = [...categories];
  let templateResults = [...initialTemplates];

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
            username: "카테고리 테스터",
            email: "category@test.dev",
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

    if (path.endsWith("/template-categories") && method === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: categoryResults.length,
            next: null,
            previous: null,
            results: categoryResults,
          },
        }),
      });
      return;
    }

    if (path.endsWith("/template-categories") && method === "POST") {
      const body = route.request().postDataJSON() as { name?: string };
      mutationLog?.categoryCreateBodies.push(body);
      if (body.name === "마플회의록") {
        await route.fulfill({
          status: 409,
          contentType: "application/json",
          body: JSON.stringify({
            errorCode: "TEMPLATE_CATEGORY_NAME_DUPLICATE",
            errorMessage: "템플릿 카테고리 이름이 이미 존재합니다.",
            body: null,
          }),
        });
        return;
      }

      const created = {
        id: 103,
        companyId: 1,
        name: body.name || "릴리즈",
        createdAt: "2026-04-22T09:30:00",
        updatedAt: "2026-04-22T09:30:00",
      };
      categoryResults = [...categoryResults, created];
      await route.fulfill({
        status: 201,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: created,
        }),
      });
      return;
    }

    const categoryDetail = categoryResults.find((category) =>
      path.endsWith(`/template-categories/${category.id}`),
    );
    if (categoryDetail && method === "PATCH") {
      const body = route.request().postDataJSON() as { name?: string };
      mutationLog?.categoryUpdateBodies?.push(body);
      if (body.name === "마플회의록" && categoryDetail.name !== "마플회의록") {
        await route.fulfill({
          status: 409,
          contentType: "application/json",
          body: JSON.stringify({
            errorCode: "TEMPLATE_CATEGORY_NAME_DUPLICATE",
            errorMessage: "템플릿 카테고리 이름이 이미 존재합니다.",
            body: null,
          }),
        });
        return;
      }

      const updated = {
        ...categoryDetail,
        name: body.name || categoryDetail.name,
        updatedAt: "2026-04-22T10:00:00",
      };
      categoryResults = categoryResults.map((category) =>
        category.id === updated.id ? updated : category,
      );
      templateResults = templateResults.map((template) =>
        template.categoryId === updated.id
          ? { ...template, categoryName: updated.name }
          : template,
      );
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: updated,
        }),
      });
      return;
    }

    if (categoryDetail && method === "DELETE") {
      mutationLog?.categoryDeleteIds?.push(categoryDetail.id);
      categoryResults = categoryResults.filter((category) => category.id !== categoryDetail.id);
      templateResults = templateResults.map((template) =>
        template.categoryId === categoryDetail.id
          ? { ...template, categoryId: null, categoryName: null }
          : template,
      );
      await route.fulfill({
        status: 204,
        contentType: "application/json",
        body: "",
      });
      return;
    }

    const templateDetail = templateResults.find((template) =>
      path.endsWith(`/templates/${template.id}`),
    );
    if (templateDetail && method === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: templateDetail,
        }),
      });
      return;
    }

    if (templateDetail && method === "PATCH") {
      mutationLog?.templateUpdateBodies.push(route.request().postData() || "");
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            ...templateDetail,
            categoryId: 103,
            categoryName: "릴리즈",
            updatedAt: "2026-04-22T09:35:00",
          },
        }),
      });
      return;
    }

    const templateDelete = templateResults.find((template) =>
      path.endsWith(`/templates/${template.id}`),
    );
    if (templateDelete && method === "DELETE") {
      templateResults = templateResults.filter((template) => template.id !== templateDelete.id);
      await route.fulfill({
        status: 204,
        contentType: "application/json",
        body: "",
      });
      return;
    }

    if (path.endsWith("/templates") && method === "GET") {
      const requestedPage = Number(url.searchParams.get("page") ?? "0");
      const requestedSize = Number(url.searchParams.get("size") ?? "100");
      const startIndex = requestedPage * requestedSize;
      const pagedTemplates = templateResults.slice(startIndex, startIndex + requestedSize);

      templateRequests.push({
        page: url.searchParams.get("page"),
        size: url.searchParams.get("size"),
        sort: url.searchParams.get("sort"),
      });

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: templateResults.length,
            next: startIndex + requestedSize < templateResults.length
              ? `/api/v1/templates?page=${requestedPage + 1}`
              : null,
            previous: requestedPage > 0 ? `/api/v1/templates?page=${requestedPage - 1}` : null,
            results: pagedTemplates,
          },
        }),
      });
      return;
    }

    if (path.endsWith("/templates") && method === "POST") {
      mutationLog?.templateCreateBodies.push(route.request().postData() || "");
      await route.fulfill({
        status: 201,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            ...templateBodies[0],
            id: 399,
            name: "신규 양식",
            categoryId: 103,
            categoryName: "릴리즈",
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

test("@template-category source contract: categories are normalized and submitted by forms", async () => {
  const types = readSource("types.ts");
  const templatesApi = readSource("api/modules/templates.ts");
  const useTemplates = readSource("hooks/useTemplates.ts");
  const useTemplateForm = readSource("pages/templates/hooks/useTemplateForm.ts");
  const templateList = readSource("pages/templates/components/TemplateList.tsx");
  const templateForm = readSource("pages/templates/components/TemplateForm.tsx");
  const appRoutes = readSource("routes/AppRoutes.tsx");
  const categoryManagementView = readSource("pages/templates/components/TemplateCategoryManagementView.tsx");

  expect(types).toContain("interface TemplateCategory");
  expect(types).toContain("categoryId");
  expect(types).toContain("categoryName");

  expect(templatesApi).toContain("/template-categories");
  expect(templatesApi).toContain("getTemplateCategories");
  expect(templatesApi).toContain("createTemplateCategory");
  expect(templatesApi).toContain("updateTemplateCategory");
  expect(templatesApi).toContain("deleteTemplateCategory");
  expect(templatesApi).toContain("`/template-categories/${id}`");
  expect(templatesApi).toContain("categoryName");

  expect(useTemplates).toContain('queryKey: ["template-categories"]');
  expect(useTemplates).toContain("import $axios from '../api/controller'");
  expect(useTemplates).not.toContain("import templatesApi from '../api/modules/templates'");
  expect(useTemplates).toContain("$axios.templates.getTemplates()");
  expect(useTemplates).toContain("$axios.templates.getTemplateCategories()");
  expect(useTemplates).toContain("$axios.templates.updateTemplateCategory()");
  expect(useTemplates).toContain("$axios.templates.deleteTemplateCategory()");
  expect(useTemplates).toContain("queryClient.setQueryData<TemplateCategory[]>");
  expect(useTemplates).toContain("handleCreateTemplateCategory");
  expect(useTemplates).toContain("handleUpdateTemplateCategory");
  expect(useTemplates).toContain("handleDeleteTemplateCategory");

  expect(useTemplateForm).toContain("formData.append('categoryId'");
  expect(useTemplateForm).toContain("formData.append('clearCategory'");

  expect(templateList).not.toContain("selectedCategoryId");
  expect(templateList).not.toContain("TemplateCategoryModal");
  expect(templateForm).toContain("새 카테고리");
  expect(templateForm).toContain("카테고리 수정/삭제");
  expect(templateForm).toContain('aria-label={`${category.name} 카테고리 수정`}');
  expect(templateForm).toContain("TemplateCategoryManagementView");
  expect(templateForm).toContain("</form>");
  expect(templateForm.indexOf("</form>")).toBeLessThan(templateForm.indexOf("<TemplateCategoryModal"));
  expect(templateForm).toContain("event.nativeEvent.isComposing");
  expect(templateForm).toContain("event.nativeEvent.keyCode === 229");

  expect(appRoutes.indexOf('/templates/categories')).toBeLessThan(appRoutes.indexOf('/templates/:id'));
  expect(readSource("pages/templates/components/TemplateCategoryModal.tsx")).not.toContain("onDeleteRequest");
  expect(categoryManagementView).toContain("변경내용 저장");
  expect(categoryManagementView).toContain("카테고리 삭제");
  expect(categoryManagementView).toContain("정말 삭제하시겠습니까?");
});

test("@template-category /templates keeps mobile management list and category creation in form", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1400, height: 1200 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto("/templates");

  await expect(page.getByRole("heading", { name: "회의 양식 관리" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "회의(보고) 양식" })).toBeVisible();
  await expect(page.getByText("우리만의 문서스타일로 만들 수 있는 기능입니다")).toBeVisible();
  await expect(page.getByRole("button", { name: "우리회사 회의 ( 보고 ) 양식 추가" })).toBeVisible();
  await expect(page.getByText("마케팅 회의")).toBeVisible();
  await expect(page.getByText("영업 회의")).toBeVisible();
  await expect(page.getByText("미분류 회의")).toBeVisible();
  await expect(page.getByRole("button", { name: "1 페이지" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("button", { name: "2 페이지" })).toBeVisible();
  await expect(page.getByRole("button", { name: "3 페이지" })).toBeVisible();
  await expect(page.getByRole("button", { name: "4 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "5 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "6 페이지" })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "전체", exact: true })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "미분류", exact: true })).toHaveCount(0);

  await page.getByRole("link", { name: /마케팅 회의/ }).click();
  await expect(page).toHaveURL(/\/templates\/301$/);
  await page.goBack();

  await page.getByRole("button", { name: "마케팅 회의 더보기" }).click();
  await page.getByRole("button", { name: "수정" }).click();
  await expect(page).toHaveURL(/\/templates\/301\/edit$/);
  await page.goBack();

  page.once("dialog", async (dialog) => {
    expect(dialog.message()).toContain("회의록 형식을 삭제할까요?");
    await dialog.accept();
  });
  await page.getByRole("button", { name: "마케팅 회의 더보기" }).click();
  await page.getByRole("button", { name: "삭제" }).click();

  await page.getByRole("button", { name: "우리회사 회의 ( 보고 ) 양식 추가" }).click();
  await expect(page).toHaveURL(/\/templates\/new$/);
  await expect(page.getByText("새 카테고리")).toBeVisible();
});

test("@template-category /templates/new uses move buttons for section ordering on PC", async ({
  page,
}) => {
  const mutationLog: TemplateCategoryMutationLog = {
    categoryCreateBodies: [],
    templateCreateBodies: [],
    templateUpdateBodies: [],
  };

  await page.setViewportSize({ width: 1400, height: 1200 });
  await seedAuth(page);
  await mockApi(page, [], templateBodies, mutationLog);

  await page.goto("/templates/new");

  await expect(page.locator('[data-testid^="drag-handle-"]')).toHaveCount(0);
  await expect(page.getByTestId("section-move-left-participants")).toBeVisible();
  await expect(page.getByTestId("section-move-right-participants")).toBeVisible();

  const sectionItems = page.locator('[data-testid^="section-item-"]');
  await expect(sectionItems).toHaveCount(6);
  await expect
    .poll(async () => sectionItems.evaluateAll((elements) =>
      elements.map((element) => element.getAttribute("data-testid")),
    ))
    .toEqual([
      "section-item-participants",
      "section-item-summary",
      "section-item-decisions",
      "section-item-schedules",
      "section-item-content",
      "section-item-remarks",
    ]);

  await page.getByTestId("section-move-right-participants").click();

  await expect
    .poll(async () => sectionItems.evaluateAll((elements) =>
      elements.map((element) => element.getAttribute("data-testid")),
    ))
    .toEqual([
      "section-item-summary",
      "section-item-participants",
      "section-item-decisions",
      "section-item-schedules",
      "section-item-content",
      "section-item-remarks",
    ]);

  await page.getByLabel("회의록 이름").fill("PC 버튼 순서 양식");
  await page.getByRole("button", { name: "저장" }).click();

  await expect.poll(() => mutationLog.templateCreateBodies.length).toBe(1);
  expect(mutationLog.templateCreateBodies[0]).toMatch(
    /name="ordersJson"[\s\S]*\["주요요약","참석자","결정사항","향후일정","회의내용","비고"\]/,
  );
});

test("@template-category /templates/new creates category outside parent form and saves selected category", async ({
  page,
}) => {
  const mutationLog: TemplateCategoryMutationLog = {
    categoryCreateBodies: [],
    templateCreateBodies: [],
    templateUpdateBodies: [],
  };

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page, [], templateBodies, mutationLog);

  await page.goto("/templates/new");
  await page.getByLabel("회의록 이름").fill("신규 양식");
  await page.getByRole("button", { name: "새 카테고리 추가" }).click();
  await expect(page.getByRole("dialog", { name: "새 카테고리 추가" })).toBeVisible();

  await page.getByRole("button", { name: "완료" }).click();
  await expect(page.getByText("카테고리명을 입력해주세요.")).toBeVisible();
  expect(mutationLog.categoryCreateBodies).toHaveLength(0);
  expect(mutationLog.templateCreateBodies).toHaveLength(0);

  await page.getByLabel("카테고리명").fill("릴리즈");
  await page.getByRole("button", { name: "완료" }).click();

  await expect.poll(() => mutationLog.categoryCreateBodies.length).toBe(1);
  expect(mutationLog.categoryCreateBodies[0]).toEqual({ name: "릴리즈" });
  expect(mutationLog.templateCreateBodies).toHaveLength(0);
  await expect(page.getByRole("dialog", { name: "새 카테고리 추가" })).toHaveCount(0);

  const createdCategoryButton = page.getByRole("button", { name: "릴리즈", exact: true });
  await expect(createdCategoryButton).toBeVisible();
  await expect(createdCategoryButton.locator("xpath=..")).toHaveClass(/bg-\[#EAF2FF\]/);

  await page.getByRole("button", { name: "저장" }).click();
  await expect.poll(() => mutationLog.templateCreateBodies.length).toBe(1);
  expect(mutationLog.templateCreateBodies[0]).toMatch(/name="categoryId"[\s\S]*103/);
});

test("@template-category /templates edit creates category and submits selected category", async ({
  page,
}) => {
  const mutationLog: TemplateCategoryMutationLog = {
    categoryCreateBodies: [],
    templateCreateBodies: [],
    templateUpdateBodies: [],
  };

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page, [], templateBodies, mutationLog);

  await page.goto("/templates/301/edit");
  await expect(page.locator("#template-name")).toHaveValue("마케팅 회의");
  await page.getByRole("button", { name: "새 카테고리 추가" }).click();
  await page.getByLabel("카테고리명").fill("릴리즈");
  await page.getByRole("button", { name: "완료" }).click();

  await expect.poll(() => mutationLog.categoryCreateBodies.length).toBe(1);
  await expect(page.getByRole("button", { name: "릴리즈", exact: true }).locator("xpath=..")).toHaveClass(/bg-\[#EAF2FF\]/);

  await page.getByRole("button", { name: "저장" }).click();
  await expect.poll(() => mutationLog.templateUpdateBodies.length).toBe(1);
  expect(mutationLog.templateUpdateBodies[0]).toMatch(/name="categoryId"[\s\S]*103/);
});

test("@template-category form management overlay preserves draft fields", async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto("/templates/new");
  await page.getByLabel("회의록 이름").fill("작성 중인 양식");
  await page.getByRole("button", { name: "카테고리 수정/삭제" }).click();
  await expect(page.getByRole("heading", { name: "카테고리 수정/삭제" })).toBeVisible();
  await expect(
    page.getByTestId("template-category-management-content").getByRole("button", { name: "카테고리 추가" }),
  ).toBeVisible();

  await page.getByRole("button", { name: "변경내용 저장" }).click();
  await expect(page.getByRole("heading", { name: "카테고리 수정/삭제" })).toHaveCount(0);
  await expect(page.getByLabel("회의록 이름")).toHaveValue("작성 중인 양식");

  await page.goto("/templates/301/edit");
  await expect(page.locator("#template-name")).toHaveValue("마케팅 회의");
  await page.locator("#template-name").fill("수정 중인 양식");
  await page.getByRole("button", { name: "카테고리 수정/삭제" }).click();
  await expect(page.getByRole("heading", { name: "카테고리 수정/삭제" })).toBeVisible();

  await page.getByRole("button", { name: "변경내용 저장" }).click();
  await expect(page.getByRole("heading", { name: "카테고리 수정/삭제" })).toHaveCount(0);
  await expect(page.locator("#template-name")).toHaveValue("수정 중인 양식");
});

test("@template-category form category pencil opens edit modal without losing draft fields", async ({ page }) => {
  const mutationLog: TemplateCategoryMutationLog = {
    categoryCreateBodies: [],
    categoryUpdateBodies: [],
    templateCreateBodies: [],
    templateUpdateBodies: [],
  };

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page, [], templateBodies, mutationLog);

  await page.goto("/templates/new");
  await page.getByLabel("회의록 이름").fill("작성 중인 양식");
  await page.getByRole("button", { name: "마플회의록 카테고리 수정" }).click();

  const createFormEditDialog = page.getByRole("dialog", { name: "카테고리 수정" });
  await expect(createFormEditDialog).toBeVisible();
  await expect(createFormEditDialog.getByRole("button", { name: "취소" })).toBeVisible();
  await expect(createFormEditDialog.getByRole("button", { name: "확인" })).toBeVisible();
  await expect(createFormEditDialog.getByRole("button", { name: "삭제" })).toHaveCount(0);
  await createFormEditDialog.getByLabel("카테고리명").fill("마플회의록 수정");
  await createFormEditDialog.getByRole("button", { name: "확인" }).click();

  await expect.poll(() => mutationLog.categoryUpdateBodies?.length ?? 0).toBe(1);
  expect(mutationLog.categoryUpdateBodies?.[0]).toEqual({ name: "마플회의록 수정" });
  await expect(page.getByRole("button", { name: "마플회의록 수정 카테고리 수정" })).toBeVisible();
  await expect(page.getByLabel("회의록 이름")).toHaveValue("작성 중인 양식");
  expect(mutationLog.templateCreateBodies).toHaveLength(0);

  await page.goto("/templates/301/edit");
  await expect(page.locator("#template-name")).toHaveValue("마케팅 회의");
  await page.locator("#template-name").fill("수정 중인 양식");
  await page.getByRole("button", { name: "사업제안 카테고리 수정" }).click();

  const editFormEditDialog = page.getByRole("dialog", { name: "카테고리 수정" });
  await expect(editFormEditDialog).toBeVisible();
  await editFormEditDialog.getByLabel("카테고리명").fill("취소될 카테고리명");
  await editFormEditDialog.getByRole("button", { name: "취소" }).click();

  await expect(editFormEditDialog).toHaveCount(0);
  expect(mutationLog.categoryUpdateBodies).toHaveLength(1);
  await expect(page.locator("#template-name")).toHaveValue("수정 중인 양식");
  expect(mutationLog.templateUpdateBodies).toHaveLength(0);
});

test("@template-category /templates/categories manages categories with add edit and delete modals", async ({
  page,
}) => {
  const mutationLog: TemplateCategoryMutationLog = {
    categoryCreateBodies: [],
    categoryUpdateBodies: [],
    categoryDeleteIds: [],
    templateCreateBodies: [],
    templateUpdateBodies: [],
  };

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page, [], templateBodies, mutationLog);

  await page.goto("/templates/categories");
  await expect(page.getByRole("heading", { name: "카테고리 수정/삭제" })).toBeVisible();
  await expect(page.getByLabel("마플회의록 카테고리명")).toHaveValue("마플회의록");
  await expect(page.getByLabel("사업제안 카테고리명")).toHaveValue("사업제안");

  await page.getByRole("button", { name: "카테고리 추가" }).click();
  const createDialog = page.getByRole("dialog", { name: "새 카테고리 추가" });
  await expect(createDialog).toBeVisible();
  await createDialog.getByLabel("카테고리명").fill("릴리즈");
  await createDialog.getByRole("button", { name: "완료" }).click();
  await expect.poll(() => mutationLog.categoryCreateBodies.length).toBe(1);
  expect(mutationLog.categoryCreateBodies[0]).toEqual({ name: "릴리즈" });
  await expect(page.getByLabel("릴리즈 카테고리명")).toHaveValue("릴리즈");

  await page.locator("article").filter({ hasText: "사업제안" }).getByRole("button", { name: "수정" }).click();
  const editDialog = page.getByRole("dialog", { name: "카테고리 수정" });
  await expect(editDialog).toBeVisible();
  await expect(editDialog.getByRole("button", { name: "취소" })).toBeVisible();
  await expect(editDialog.getByRole("button", { name: "확인" })).toBeVisible();
  await expect(editDialog.getByRole("button", { name: "삭제" })).toHaveCount(0);
  await editDialog.getByLabel("카테고리명").fill("취소될 카테고리명");
  await editDialog.getByRole("button", { name: "취소" }).click();
  expect(mutationLog.categoryUpdateBodies).toHaveLength(0);

  await page.locator("article").filter({ hasText: "사업제안" }).getByRole("button", { name: "수정" }).click();
  await expect(editDialog).toBeVisible();
  await editDialog.getByLabel("카테고리명").fill("사업 제안 수정");
  await editDialog.getByRole("button", { name: "확인" }).click();
  await expect.poll(() => mutationLog.categoryUpdateBodies?.length ?? 0).toBe(1);
  expect(mutationLog.categoryUpdateBodies?.[0]).toEqual({ name: "사업 제안 수정" });
  await expect(page.getByLabel("사업 제안 수정 카테고리명")).toHaveValue("사업 제안 수정");

  await page.locator("article").filter({ hasText: "사업 제안 수정" }).getByRole("button", { name: "삭제" }).click();
  const deleteDialog = page.getByRole("dialog", { name: "카테고리 삭제" });
  await expect(deleteDialog).toBeVisible();
  await expect(deleteDialog.getByText("정말 삭제하시겠습니까?")).toBeVisible();
  await deleteDialog.getByRole("button", { name: "취소" }).click();
  expect(mutationLog.categoryDeleteIds).toHaveLength(0);
  await expect(page.getByLabel("사업 제안 수정 카테고리명")).toHaveValue("사업 제안 수정");

  await page.locator("article").filter({ hasText: "사업 제안 수정" }).getByRole("button", { name: "삭제" }).click();
  await expect(deleteDialog).toBeVisible();
  await deleteDialog.getByRole("button", { name: "확인" }).click();
  await expect.poll(() => mutationLog.categoryDeleteIds?.length ?? 0).toBe(1);
  expect(mutationLog.categoryDeleteIds).toEqual([102]);
  await expect(page.getByLabel("사업 제안 수정 카테고리명")).toHaveCount(0);
});

test("@template-category edit duplicate error stays inside edit modal", async ({ page }) => {
  const mutationLog: TemplateCategoryMutationLog = {
    categoryCreateBodies: [],
    categoryUpdateBodies: [],
    templateCreateBodies: [],
    templateUpdateBodies: [],
  };

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page, [], templateBodies, mutationLog);

  await page.goto("/templates/categories");
  await page.locator("article").filter({ hasText: "사업제안" }).getByRole("button", { name: "수정" }).click();
  const editDialog = page.getByRole("dialog", { name: "카테고리 수정" });
  await editDialog.getByLabel("카테고리명").fill("마플회의록");
  await editDialog.getByRole("button", { name: "확인" }).click();

  await expect.poll(() => mutationLog.categoryUpdateBodies?.length ?? 0).toBe(1);
  await expect(editDialog).toBeVisible();
  await expect(editDialog.getByText("템플릿 카테고리 이름이 이미 존재합니다.")).toBeVisible();
  expect(mutationLog.templateUpdateBodies).toHaveLength(0);
});

test("@template-category duplicate category error stays inside modal", async ({ page }) => {
  const mutationLog: TemplateCategoryMutationLog = {
    categoryCreateBodies: [],
    templateCreateBodies: [],
    templateUpdateBodies: [],
  };

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page, [], templateBodies, mutationLog);

  await page.goto("/templates/new");
  await page.getByRole("button", { name: "새 카테고리 추가" }).click();
  await page.getByLabel("카테고리명").fill("마플회의록");
  await page.getByRole("button", { name: "완료" }).click();

  await expect.poll(() => mutationLog.categoryCreateBodies.length).toBe(1);
  await expect(page.getByRole("dialog", { name: "새 카테고리 추가" })).toBeVisible();
  await expect(page.getByText("템플릿 카테고리 이름이 이미 존재합니다.")).toBeVisible();
  expect(mutationLog.templateCreateBodies).toHaveLength(0);
});

test("@template-category /templates requests page size 5 and backs up after deleting last page item", async ({
  page,
}) => {
  const templateRequests: TemplateListRequestLog[] = [];

  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page, templateRequests);

  await page.goto("/templates");

  await expect(page.getByRole("button", { name: "1 페이지" })).toHaveAttribute("aria-current", "page");
  await page.getByRole("button", { name: "다음 페이지" }).click();

  await expect.poll(() => {
    const latestRequest = templateRequests[templateRequests.length - 1];
    return latestRequest ? `${latestRequest.page}:${latestRequest.size}:${latestRequest.sort}` : "";
  }).toBe("1:5:createdAt,desc");

  await page.getByRole("button", { name: "3 페이지" }).click();
  await expect(page.getByRole("link", { name: /운영 회의 11/ })).toBeVisible();
  await expect(page.getByRole("button", { name: "3 페이지" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("button", { name: "다음 페이지" })).toBeDisabled();

  page.once("dialog", async (dialog) => {
    expect(dialog.message()).toContain("회의록 형식을 삭제할까요?");
    await dialog.accept();
  });
  await page.getByRole("button", { name: "운영 회의 11 더보기" }).click();
  await page.getByRole("button", { name: "삭제" }).click();

  await expect(page.getByRole("button", { name: "2 페이지" })).toHaveAttribute("aria-current", "page");
  await expect.poll(() => {
    const latestRequest = templateRequests[templateRequests.length - 1];
    return latestRequest ? `${latestRequest.page}:${latestRequest.size}` : "";
  }).toBe("1:5");
});

test("@template-category /templates keeps pagination visible for empty list", async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page, [], []);

  await page.goto("/templates");

  await expect(page.getByText("등록된 회의(보고) 양식이 없습니다.")).toBeVisible();
  await expect(page.getByRole("button", { name: "이전 페이지" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "1 페이지" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("button", { name: "다음 페이지" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "2 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "5 페이지, 사용할 수 없음" })).toBeDisabled();
});

test("@template-category custom section Enter ignores IME composition and adds once", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockApi(page);

  await page.goto("/templates/new");

  const addSectionInput = page.getByTestId("add-section-input");
  await expect(addSectionInput).toBeVisible();
  await addSectionInput.fill("이름");
  await addSectionInput.dispatchEvent("keydown", {
    key: "Enter",
    code: "Enter",
    isComposing: true,
  });

  await expect(page.locator('[data-testid^="section-item-custom_"]')).toHaveCount(0);

  await addSectionInput.dispatchEvent("keydown", {
    key: "Enter",
    code: "Enter",
    isComposing: false,
  });

  await expect(page.locator('[data-testid^="section-item-custom_"]')).toHaveCount(1);
  await expect(page.getByTestId("section-input-custom_0")).toHaveValue("이름");
  await expect(page.locator('[data-testid^="section-input-custom_"]')).toHaveCount(1);
  const customSectionNames = await page
    .locator('[data-testid^="section-input-custom_"]')
    .evaluateAll((elements) => elements.map((element) => (element as HTMLInputElement).value));
  expect(customSectionNames).not.toContain("름");
});
