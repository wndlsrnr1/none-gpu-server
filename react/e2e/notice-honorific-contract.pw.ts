import { readFile } from "node:fs/promises";
import { expect, test, Page, Route } from "@playwright/test";

const mockNoticeDetail = {
  id: "notice-template-refresh",
  title: "회의록 양식 추천 흐름이 더 빨라졌습니다",
  summary: "템플릿 선택 화면 응답성을 다듬어 반복 사용 시 체감 속도를 높였습니다.",
  content: [
    "최근 자주 쓰는 회의 양식을 다시 고르실 때 대기 시간이 길게 느껴지던 구간을 정리했습니다.",
    "양식 선택, 미리 보기 진입, 생성 단계 이동이 한 흐름으로 이어지도록 화면 전환 타이밍을 맞추었습니다.",
    "같은 부서에서 반복적으로 회의록을 만드는 팀은 이전보다 더 빠르게 초안을 시작하실 수 있습니다.",
  ],
  category: "UPDATE",
  publishedAt: "2026-03-31T09:00:00+09:00",
  createdAt: "2026-03-31T09:00:00+09:00",
  updatedAt: "2026-03-31T09:00:00+09:00",
  isPinned: true,
  isNew: true,
  audience: "ALL",
};

const mockNoticeCategories = [
  { code: "UPDATE", label: "서비스 업데이트", displayOrder: 10, isActive: true },
  { code: "MAINTENANCE", label: "점검 안내", displayOrder: 20, isActive: true },
  { code: "GUIDE", label: "사용 안내", displayOrder: 30, isActive: true },
  { code: "POLICY", label: "정책 공지", displayOrder: 40, isActive: true },
  { code: "RELEASE", label: "릴리즈", displayOrder: 50, isActive: true },
];

function getMockNoticeResults(url: URL): Array<typeof mockNoticeDetail> {
  const category = url.searchParams.get("category");
  const keyword = url.searchParams.get("keyword")?.trim().toLowerCase() ?? "";
  const searchableText = [
    mockNoticeDetail.title,
    mockNoticeDetail.summary,
    ...mockNoticeDetail.content,
  ].join(" ").toLowerCase();
  const matchesCategory = !category || category === mockNoticeDetail.category;
  const matchesKeyword = keyword.length === 0 || searchableText.includes(keyword);

  return matchesCategory && matchesKeyword ? [mockNoticeDetail] : [];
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
        name: "공지사항 문구 테스터",
        email: "notice-copy@test.dev",
      }),
    );
  });
}

async function mockAppBootstrapApi(page: Page): Promise<void> {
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
            username: "공지사항 문구 테스터",
            email: "notice-copy@test.dev",
            phoneNumber: "010-1111-2222",
            type: "USER",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/notices") && route.request().method() === "GET") {
      const results = getMockNoticeResults(url);

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: results.length,
            next: null,
            previous: null,
            results,
          },
        }),
      });
      return;
    }

    if (path.endsWith("/notices/categories") && route.request().method() === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: mockNoticeCategories,
        }),
      });
      return;
    }

    if (path.endsWith("/notices/notice-template-refresh") && route.request().method() === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: mockNoticeDetail,
        }),
      });
      return;
    }

    if (path.endsWith("/notices/unknown-notice-id") && route.request().method() === "GET") {
      await route.fulfill({
        status: 404,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: "NOTICE_NOT_FOUND",
          errorMessage: "공지 내용을 찾지 못했습니다.",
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

    if (path.endsWith("/minutes")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: 0,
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

async function expectFullBleedHeader(page: Page): Promise<void> {
  const headerBox = await page.locator("header").first().boundingBox();

  expect(headerBox).not.toBeNull();

  if (!headerBox) {
    throw new Error("missing notice header box");
  }

  expect(headerBox.x).toBeLessThanOrEqual(1);
  expect(Math.abs(headerBox.width - page.viewportSize()!.width)).toBeLessThanOrEqual(1);
}

async function expectCenteredContent(
  page: Page,
  testId: string,
  maxWidth: number,
): Promise<void> {
  const box = await page.getByTestId(testId).boundingBox();
  const viewportWidth = page.viewportSize()!.width;

  expect(box).not.toBeNull();

  if (!box) {
    throw new Error(`missing ${testId} box`);
  }

  expect(box.width).toBeLessThanOrEqual(maxWidth);
  expect(box.width).toBeLessThanOrEqual(viewportWidth);
  expect(Math.abs(box.x - (viewportWidth - box.width) / 2)).toBeLessThanOrEqual(2);
}

test("@notice-honorific notice list and detail use respectful copy", async ({
  page,
}) => {
  await seedAuth(page);
  await mockAppBootstrapApi(page);
  await page.setViewportSize({ width: 375, height: 812 });

  await page.goto("/notice");
  await expect(page.getByRole("heading", { name: "공지사항" })).toBeVisible();
  await expect(page.getByRole("button", { name: "전체", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "서비스 업데이트", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "점검 안내", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "사용 안내", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "정책 공지", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "릴리즈", exact: true })).toBeVisible();
  await expect(page.getByPlaceholder("공지 검색")).toBeVisible();
  await expect(page.getByRole("button", { name: "이전 페이지" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "1 페이지" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("button", { name: "2 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "5 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "다음 페이지" })).toBeDisabled();
  await expect(page.getByText("궁금한 점이 있으신가요?")).toBeVisible();
  await expect(page.getByText("답변이 필요하면 1:1 문의로 남겨주세요.")).toBeVisible();
  await expect(page.getByRole("button", { name: "1:1 문의하기" })).toBeVisible();
  await expect(
    page.getByRole("button", { name: /회의록 양식 추천 흐름이 더 빨라졌습니다/ }),
  ).toBeVisible();
  const firstNoticeCard = page
    .getByRole("button", { name: /회의록 양식 추천 흐름이 더 빨라졌습니다/ })
    .first();
  await expect(firstNoticeCard).toBeVisible();
  const noticeCardMetrics = await firstNoticeCard.evaluate((element) => ({
    clientHeight: element.clientHeight,
    scrollHeight: element.scrollHeight,
  }));
  expect(noticeCardMetrics.scrollHeight).toBeLessThanOrEqual(noticeCardMetrics.clientHeight);
  await expect(page.getByText("서비스 공지")).toHaveCount(0);
  await expect(page.getByRole("link", { name: "공지/요청" })).toBeVisible();

  await page.getByRole("button", { name: "1:1 문의하기" }).click();
  await expect(page).toHaveURL(/\/support\/new$/);
  await expect(page.getByRole("heading", { name: "1:1 문의하기" })).toBeVisible();

  await page.goto("/notice");
  await expect(page.getByRole("button", { name: "1:1 문의하기" })).toBeVisible();

  await page.getByPlaceholder("공지 검색").fill("없는 검색어");
  await expect(page.getByText("검색 결과가 없습니다.")).toBeVisible();
  await expect(
    page.getByText("검색어나 카테고리를 바꾸시면 다른 공지를 보실 수 있습니다."),
  ).toBeVisible();
  await expect(page.getByRole("button", { name: "이전 페이지" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "1 페이지" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("button", { name: "2 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "5 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "다음 페이지" })).toBeDisabled();

  await page.getByRole("button", { name: "릴리즈", exact: true }).click();
  await expect(page).toHaveURL(/category=RELEASE/);

  await page.goto("/notice/notice-template-refresh");
  await expect(page.getByRole("heading", { name: "공지사항" })).toBeVisible();
  await expect(page.getByText("서비스 업데이트")).toBeVisible();
  await expect(page.getByText("2026-03-31")).toBeVisible();
  await expect(page.getByRole("heading", { name: "회의록 양식 추천 흐름이 더 빨라졌습니다" })).toBeVisible();
  await expect(
    page.getByText("템플릿 선택 화면 응답성을 다듬어 반복 사용 시 체감 속도를 높였습니다."),
  ).toHaveCount(0);
  await expect(
    page.getByText("최근 자주 쓰는 회의 양식을 다시 고르실 때 대기 시간이 길게 느껴지던 구간을 정리했습니다."),
  ).toBeVisible();
  await expect(page.getByRole("link", { name: "공지/요청" })).toBeVisible();

  await page.goto("/notice/notice-template-refresh?category=UPDATE&keyword=회의록");
  await page.getByRole("button", { name: "목록" }).click();
  await expect(page).toHaveURL(/\/notice\?category=UPDATE&keyword=%ED%9A%8C%EC%9D%98%EB%A1%9D$/);
  await expect(
    page.getByRole("button", { name: /회의록 양식 추천 흐름이 더 빨라졌습니다/ }),
  ).toBeVisible();
});

test("@notice-responsive notice pages use full-bleed headers and centered desktop content", async ({
  page,
}) => {
  await seedAuth(page);
  await mockAppBootstrapApi(page);

  for (const viewport of [
    { width: 375, height: 812 },
    { width: 1440, height: 810 },
    { width: 1920, height: 1080 },
  ]) {
    await page.setViewportSize(viewport);

    await page.goto("/notice");
    await expectFullBleedHeader(page);
    await expectCenteredContent(page, "notice-list-content", viewport.width >= 1440 ? 896 : 360);

    await page.goto("/notice/notice-template-refresh");
    await expectFullBleedHeader(page);
    await expectCenteredContent(page, "notice-detail-content", viewport.width >= 1440 ? 896 : 360);
  }
});

test("@notice-mobile-layout source contract for notice list design", async () => {
  const noticePage = await readFile("pages/notice/NoticePage.tsx", "utf8");
  const noticeDetailPage = await readFile("pages/notice/NoticeDetailPage.tsx", "utf8");
  const appRoutes = await readFile("routes/AppRoutes.tsx", "utf8");
  const noticeApi = await readFile("api/modules/notices.ts", "utf8");
  const noticeHooks = await readFile("hooks/useNotices.ts", "utf8");
  const appPageLayout = await readFile("components/layout/AppPageLayout.tsx", "utf8");
  const noticeConstants = await readFile("pages/notice/constants.ts", "utf8");
  const bottomNavigationHiddenRoutes = await readFile(
    "components/navigation/bottomNavigationHiddenRoutes.json",
    "utf8",
  );
  const indexCss = await readFile("index.css", "utf8");

  expect(noticePage).not.toContain("import { Header");
  expect(noticePage).not.toContain("max-w-[22.5rem]");
  expect(noticePage).toContain("AppPageHeader");
  expect(noticePage).toContain("AppPageContent");
  expect(noticePage).toContain("Pagination");
  expect(noticePage).toContain("useNotices");
  expect(noticePage).toContain('ariaLabel="공지사항 페이지"');
  expect(noticePage).toContain("totalItems={totalCount}");
  expect(noticePage).toContain("itemsPerPage={pageSize}");
  expect(noticePage).toContain("onPageChange={setPage}");
  expect(noticePage).not.toContain("max-w-[var(--app-header-inner-max)]");
  expect(noticePage).not.toContain("max-w-[var(--app-list-max)]");
  expect(noticePage).toContain('data-testid="notice-list-content"');
  expect(appPageLayout).toContain("h-[3.5rem]");
  expect(appPageLayout).toContain("px-[var(--app-page-padding)]");
  expect(noticePage).toContain("pb-[6rem]");
  expect(noticePage).toContain("pt-[1.5rem]");
  expect(noticePage).toContain("h-[2.75rem]");
  expect(noticePage).toContain("min-h-[5.125rem]");
  expect(noticePage).toContain("min-h-[5.1875rem]");
  expect(noticePage).toContain("gap-[0.625rem]");
  expect(noticePage).toContain("leading-[1.375rem]");
  expect(noticePage).not.toContain("h-[5.125rem] w-full flex-col items-start gap-[1rem]");
  expect(noticePage).toContain("rounded-[0.75rem]");
  expect(noticePage).toContain("#F8FAFC");
  expect(noticePage).toContain("#EEF2F6");
  expect(noticePage).toContain("#E3E8EF");
  expect(noticePage).toContain("#B9D7FF");
  expect(noticePage).toContain("#2B7FFF");
  expect(noticePage).toContain("/support/new");
  expect(noticePage).toContain("/assets/notice/search-md.svg");
  expect(noticePage).not.toContain("useNoticeBoard");
  expect(noticeConstants).not.toContain("NOTICE_ITEMS");
  expect(bottomNavigationHiddenRoutes).not.toContain('"path": "/notice"');
  expect(bottomNavigationHiddenRoutes).not.toContain('"path": "/notice/:id"');

  expect(noticeDetailPage).not.toContain("import { Header");
  expect(noticeDetailPage).not.toContain("max-w-[22.5rem]");
  expect(noticeDetailPage).toContain("AppPageHeader");
  expect(noticeDetailPage).toContain("AppPageContent");
  expect(noticeDetailPage).toContain("useNotice");
  expect(noticeDetailPage).not.toContain("max-w-[var(--app-header-inner-max)]");
  expect(noticeDetailPage).not.toContain("max-w-[var(--app-article-max)]");
  expect(noticeDetailPage).toContain('data-testid="notice-detail-content"');
  expect(appPageLayout).toContain("h-[3.5rem]");
  expect(appPageLayout).toContain("px-[var(--app-page-padding)]");
  expect(noticeDetailPage).toContain("pb-[6rem]");
  expect(noticeDetailPage).toContain("pt-[1.5rem]");
  expect(noticeDetailPage).toContain("h-[33.875rem]");
  expect(noticeDetailPage).toContain("min-h-[1.375rem]");
  expect(noticeDetailPage).toContain("leading-[1.375rem]");
  expect(noticeDetailPage).toContain("rounded-[0.75rem]");
  expect(noticeDetailPage).toContain("#F8FAFC");
  expect(noticeDetailPage).toContain("#EEF2F6");
  expect(noticeDetailPage).toContain("#E3E8EF");
  expect(noticeDetailPage).toContain("publishedAt.slice(0, 10)");
  expect(noticeDetailPage).not.toContain("findNoticeById");

  expect(appRoutes).not.toContain('path="/notice/new"');
  expect(appRoutes).not.toContain('path="/notice/:id/edit"');
  expect(appRoutes).not.toContain('path="/admin/notices"');
  expect(appRoutes).not.toContain("AdminRoute");
  expect(noticeApi).toContain('"/notices"');
  expect(noticeApi).not.toContain('"/admin/notices"');
  expect(noticeApi).not.toContain('"/admin/notices/bulk-delete"');
  expect(noticeApi).not.toContain('"/replies"');
  expect(noticeHooks).toContain("useNotices");
  expect(noticeHooks).toContain("useNotice");
  expect(noticeHooks).not.toContain("useAdminNotices");
  expect(noticeHooks).not.toContain("useCreateNotice");
  expect(noticeHooks).not.toContain("useUpdateNotice");
  expect(noticeHooks).not.toContain("useDeleteNotice");
  expect(noticeHooks).not.toContain("invalidateQueries");

  expect(indexCss).toContain("--app-page-padding: 1.25rem");
  expect(indexCss).toContain("--app-content-max: 22.5rem");
  expect(indexCss).toContain("--app-header-inner-max: var(--app-content-max)");
  expect(indexCss).toContain("--app-list-max: var(--app-content-max)");
  expect(indexCss).toContain("--app-article-max: var(--app-content-max)");
  expect(indexCss).toContain("--app-document-max: var(--app-content-max)");
  expect(indexCss).toContain("--app-content-max: 40rem");
  expect(indexCss).toContain("--app-content-max: 48rem");
  expect(indexCss).toContain("--app-content-max: 56rem");
  expect(indexCss).toContain("@media (min-width: 48rem)");
  expect(indexCss).toContain("@media (min-width: 64rem)");
  expect(indexCss).toContain("@media (min-width: 90rem)");
});

test("@notice-honorific missing notice detail uses respectful fallback copy", async ({
  page,
}) => {
  await seedAuth(page);
  await mockAppBootstrapApi(page);

  await page.goto("/notice/unknown-notice-id");
  await expect(page.getByText("공지 내용을 찾지 못했습니다.")).toBeVisible();
  await expect(
    page.getByText("삭제되었거나 잘못된 경로일 수 있습니다."),
  ).toBeVisible();
});
