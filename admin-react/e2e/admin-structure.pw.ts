import { expect, test } from "@playwright/test";
import { existsSync, readdirSync, readFileSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const projectRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");

test("관리자 route page 파일은 domain directory 아래에만 둔다", async (): Promise<void> => {
  const pagesDir = path.join(projectRoot, "pages");
  const topLevelPageFiles = readdirSync(pagesDir, { withFileTypes: true })
    .filter((entry): boolean => entry.isFile() && entry.name.endsWith("Page.tsx"))
    .map((entry): string => entry.name);

  expect(topLevelPageFiles).toEqual([]);
});

test("관리자 라우팅은 react의 domain/sub-route 배치 규칙을 따른다", async (): Promise<void> => {
  const routesSource = readFileSync(path.join(projectRoot, "routes/AppRoutes.tsx"), "utf8");
  const layoutSource = readFileSync(path.join(projectRoot, "layout/AdminLayout.tsx"), "utf8");
  const requiredPageFiles = [
    "pages/orders/detail/OrderDetailPage.tsx",
    "pages/products/create/ProductCreatePage.tsx",
    "pages/products/detail/ProductDetailPage.tsx",
    "pages/products/edit/ProductEditPage.tsx",
    "pages/products/components/ProductForm.tsx",
    "pages/credits/CreditsPage.tsx",
    "pages/users/create/UserCreatePage.tsx",
    "pages/users/detail/UserDetailPage.tsx",
    "pages/users/components/UserAccountModals.tsx",
    "pages/notices/create/NoticeCreatePage.tsx",
    "pages/notices/detail/NoticeDetailPage.tsx",
    "pages/notices/edit/NoticeEditPage.tsx",
    "pages/notices/components/NoticeCategoryManagementPanel.tsx",
    "pages/notices/components/NoticeForm.tsx",
    "pages/notices/components/NoticeListPanel.tsx",
    "pages/support-inquiries/SupportInquiriesPage.tsx",
    "pages/support-inquiries/detail/SupportInquiryDetailPage.tsx",
    "pages/vendors/components/VendorConfigModal.tsx"
  ];
  const disallowedRootSubRoutePages = [
    "pages/orders/OrderDetailPage.tsx",
    "pages/products/ProductDetailPage.tsx",
    "pages/products/ProductFormPage.tsx",
    "pages/users/UserCreatePage.tsx",
    "pages/users/UserDetailPage.tsx",
    "pages/notices/NoticeCategoriesPage.tsx",
    "pages/notices/NoticeDetailPage.tsx",
    "pages/notices/NoticeFormPage.tsx",
    "pages/support/SupportInquiriesPage.tsx",
    "pages/support/SupportInquiryDetailPage.tsx"
  ];

  expect(existsSync(path.join(projectRoot, "pages/login/LoginPage.tsx"))).toBe(true);
  expect(existsSync(path.join(projectRoot, "pages/auth/LoginPage.tsx"))).toBe(false);
  for (const pageFile of requiredPageFiles) {
    expect(existsSync(path.join(projectRoot, pageFile)), `${pageFile} should exist`).toBe(true);
  }
  for (const pageFile of disallowedRootSubRoutePages) {
    expect(existsSync(path.join(projectRoot, pageFile)), `${pageFile} should not remain flat`).toBe(false);
  }
  expect(routesSource).toContain('from "../pages/login/LoginPage"');
  expect(routesSource).toContain('from "../pages/products/create/ProductCreatePage"');
  expect(routesSource).toContain('from "../pages/products/edit/ProductEditPage"');
  expect(routesSource).toContain('from "../pages/credits/CreditsPage"');
  expect(routesSource).not.toContain('from "../pages/notices/categories/NoticeCategoriesPage"');
  expect(routesSource).toContain('from "../pages/support-inquiries/SupportInquiriesPage"');
  expect(routesSource).toContain('from "../pages/support-inquiries/detail/SupportInquiryDetailPage"');
  expect(routesSource).toContain('path="/notices/categories" element={<Navigate replace to="/notices?tab=categories" />}');
  expect(routesSource).toContain('path="/credits"');
  expect(routesSource).toContain('path="/notice-categories" element={<Navigate replace to="/notices?tab=categories" />}');
  expect(routesSource.indexOf('path="/notices/categories"')).toBeLessThan(
    routesSource.indexOf('path="/notices/:noticeId"')
  );
  expect(layoutSource).not.toContain('to: "/notices/categories"');
  expect(layoutSource).toContain('to: "/credits"');
});

test("지원하지 않는 시스템 프롬프트 관리 코드는 관리자 프론트에서 제거한다", async (): Promise<void> => {
  const checkedFiles = [
    "routes/AppRoutes.tsx",
    "layout/AdminLayout.tsx",
    "api/modules/admin.ts",
    "types.ts"
  ];

  for (const file of checkedFiles) {
    const content = readFileSync(path.join(projectRoot, file), "utf8");
    expect(content).not.toContain("PromptManagementPage");
    expect(content).not.toContain("/prompts");
    expect(content).not.toContain("SystemPrompt");
  }
});
