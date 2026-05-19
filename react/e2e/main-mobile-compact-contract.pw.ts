import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { expect, test, Page, Route } from "@playwright/test";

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
        name: "모바일 컴팩트 테스터",
        email: "main-compact@test.dev",
      }),
    );
  });
}

const mainDashboardCategories = [
  {
    id: 101,
    companyId: 1,
    name: "마플회의록",
    createdAt: "2026-03-01T09:00:00",
    updatedAt: "2026-03-01T09:00:00",
  },
  {
    id: 102,
    companyId: 1,
    name: "고객인터뷰",
    createdAt: "2026-03-01T09:00:00",
    updatedAt: "2026-03-01T09:00:00",
  },
];

async function mockMainDashboardApi(
  page: Page,
  categoryResults = mainDashboardCategories,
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
            id: 9,
            username: "모바일 컴팩트 테스터",
            email: "main-compact@test.dev",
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

    if (path.endsWith("/template-categories")) {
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

    if (path.endsWith("/templates")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: 2,
            next: null,
            previous: null,
            results: [
              {
                id: 301,
                companyId: 1,
                categoryId: 101,
                categoryName: "마플회의록",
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
                createdAt: "2026-03-01T09:00:00",
                updatedAt: "2026-03-01T09:00:00",
              },
              {
                id: 302,
                companyId: 1,
                categoryId: 102,
                categoryName: "고객인터뷰",
                departmentName: "QA",
                name: "아이디어 회의",
                description: "고객 인터뷰 회의록",
                logPosition: "TOP_LEFT",
                emailRecipients: [],
                orders: [],
                logoFileUrl: null,
                isDefault: false,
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
                createdAt: "2026-03-01T09:00:00",
                updatedAt: "2026-03-01T09:00:00",
              },
            ],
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
            count: 3,
            results: [
              {
                id: "compact-meeting-1",
                sessionId: "compact-session-1",
                title: "모바일 첫 화면 압축 검증을 위한 아주 긴 최근 회의 제목 첫 번째 항목",
                meetingAt: "2026-03-15T09:00:00",
                summary: "첫 번째 회의",
                templateName: "기본 템플릿",
                author: "홍길동",
                departmentName: "QA",
                createdAt: "2026-03-15T09:00:00.000Z",
                updatedAt: "2026-03-15T09:00:00.000Z",
                logoFileUrl: null,
                logoPosition: "top-left",
                emailRecipients: ["main-compact@test.dev"],
              },
              {
                id: "compact-meeting-2",
                sessionId: "compact-session-2",
                title: "모바일 첫 화면 압축 검증을 위한 아주 긴 최근 회의 제목 두 번째 항목",
                meetingAt: "2026-03-14T09:00:00",
                summary: "두 번째 회의",
                templateName: "아이디어 회의",
                author: "홍길동",
                departmentName: "QA",
                createdAt: "2026-03-14T09:00:00.000Z",
                updatedAt: "2026-03-14T09:00:00.000Z",
                logoFileUrl: null,
                logoPosition: "top-left",
                emailRecipients: ["main-compact@test.dev"],
              },
              {
                id: "compact-meeting-3",
                sessionId: "compact-session-3",
                title: "모바일 첫 화면 압축 검증을 위한 아주 긴 최근 회의 제목 세 번째 항목",
                meetingAt: "2026-03-13T09:00:00",
                summary: "세 번째 회의",
                templateName: "기본 템플릿",
                author: "홍길동",
                departmentName: "QA",
                createdAt: "2026-03-13T09:00:00.000Z",
                updatedAt: "2026-03-13T09:00:00.000Z",
                logoFileUrl: null,
                logoPosition: "top-left",
                emailRecipients: ["main-compact@test.dev"],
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

async function mockMainDashboardApiWithoutCategories(page: Page): Promise<void> {
  await mockMainDashboardApi(page, []);
}

function expectBoxToFillViewport(
  box: NonNullable<Awaited<ReturnType<Page["locator"]>["boundingBox"]>>,
  viewportWidth: number,
): void {
  expect(Math.abs(box.x)).toBeLessThanOrEqual(1);
  expect(Math.abs(box.width - viewportWidth)).toBeLessThanOrEqual(1);
}

function expectBoxToUseContentInset(
  box: NonNullable<Awaited<ReturnType<Page["locator"]>["boundingBox"]>>,
  viewportWidth: number,
): void {
  const wrapperWidth = Math.min(viewportWidth, 360);
  const wrapperX = (viewportWidth - wrapperWidth) / 2;

  expect(Math.abs(box.x - (wrapperX + 20))).toBeLessThanOrEqual(1);
  expect(Math.abs(box.width - (wrapperWidth - 40))).toBeLessThanOrEqual(1);
}

async function expectFullBleedHeader(page: Page): Promise<void> {
  const headerBox = await page.locator("header").first().boundingBox();

  expect(headerBox).not.toBeNull();

  if (!headerBox) {
    throw new Error("missing main header box");
  }

  expectBoxToFillViewport(headerBox, page.viewportSize()!.width);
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

interface HitTestPoint {
  label: string;
  x: number;
  y: number;
}

interface HitTestResult {
  label: string;
  ownsPoint: boolean;
  tagName: string | null;
  testId: string | null;
  text: string | null;
}

interface ElementPaintStyle {
  backgroundColor: string;
  backgroundImage: string;
}

async function expectLocatorToOwnViewportPoints(
  locator: ReturnType<Page["locator"]>,
  points: HitTestPoint[],
): Promise<void> {
  const hitResults = await locator.evaluate(
    (target: Element, testPoints: HitTestPoint[]): HitTestResult[] =>
      testPoints.map((point: HitTestPoint): HitTestResult => {
        const hitElement = document.elementFromPoint(point.x, point.y);

        return {
          label: point.label,
          ownsPoint:
            hitElement !== null &&
            (hitElement === target || target.contains(hitElement)),
          tagName: hitElement?.tagName ?? null,
          testId: hitElement?.getAttribute("data-testid") ?? null,
          text: hitElement?.textContent?.trim().slice(0, 80) ?? null,
        };
      }),
    points,
  );

  for (const hitResult of hitResults) {
    expect(
      hitResult.ownsPoint,
      `${hitResult.label} was covered by ${hitResult.tagName ?? "nothing"} ${
        hitResult.testId ?? ""
      } ${hitResult.text ?? ""}`.trim(),
    ).toBe(true);
  }
}

async function expectLocatorToHaveOpaqueBackgroundPaint(
  locator: ReturnType<Page["locator"]>,
): Promise<void> {
  const paintStyle = await locator.evaluate(
    (target: Element): ElementPaintStyle => {
      const computedStyle = getComputedStyle(target);

      return {
        backgroundColor: computedStyle.backgroundColor,
        backgroundImage: computedStyle.backgroundImage,
      };
    },
  );

  expect(
    paintStyle.backgroundColor,
    `expected CTA background color to be opaque, got ${paintStyle.backgroundColor}`,
  ).not.toBe("rgba(0, 0, 0, 0)");
  expect(
    paintStyle.backgroundImage,
    `expected CTA gradient paint, got ${paintStyle.backgroundImage}`,
  ).toContain("gradient");
}

test("@main-mobile-compact mobile first fold shows main CTAs, three recent previews, and bottom tabs", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 829 });
  await seedAuth(page);
  await mockMainDashboardApi(page);

  await page.goto("/main");
  const activeUploadButton = page.getByRole("button", { name: "회의 업로드" });
  const activeStartButton = page.getByRole("button", { name: "회의 시작" });

  await expect(activeUploadButton).toHaveCount(1);
  await expect(activeStartButton).toHaveCount(1);
  await expect(activeUploadButton).toBeVisible();
  await expect(activeStartButton).toBeVisible();
  await expect(
    page.getByRole("button", { name: "회의(미팅·보고서) 양식만들기" }),
  ).toBeVisible();

  const recentRows = page.getByTestId("main-recent-meeting-item");
  await expect(recentRows).toHaveCount(3);

  const rootFontSize = await page.evaluate((): number =>
    parseFloat(getComputedStyle(document.documentElement).fontSize),
  );
  const recentListBox = await page.getByTestId("main-recent-list").boundingBox();
  expect(recentListBox).not.toBeNull();

  if (!recentListBox) {
    throw new Error("missing recent list bounding box on /main");
  }

  expect(Math.abs(recentListBox.height - 13.25 * rootFontSize)).toBeLessThanOrEqual(
    1,
  );

  await expect(page.getByRole("link", { name: "홈" })).toBeVisible();
  await expect(page.getByRole("link", { name: "공지/요청" })).toBeVisible();
  await expect(page.getByRole("link", { name: "회의 기록" })).toBeVisible();
  await expect(page.getByRole("link", { name: "주요 일정" })).toBeVisible();
  await expect(page.getByRole("link", { name: "마이" })).toBeVisible();
  const viewportHeight = page.viewportSize()?.height ?? 666;

  const recordButtonBox = await activeStartButton.boundingBox();
  const uploadButtonBox = await activeUploadButton.boundingBox();

  expect(recordButtonBox).not.toBeNull();
  expect(uploadButtonBox).not.toBeNull();

  if (!recordButtonBox || !uploadButtonBox) {
    throw new Error("missing CTA bounding boxes on /main");
  }

  const shortcutGap = recordButtonBox.y - (uploadButtonBox.y + uploadButtonBox.height);

  expect(recordButtonBox.y + recordButtonBox.height).toBeLessThanOrEqual(
    viewportHeight,
  );
  expect(uploadButtonBox.y + uploadButtonBox.height).toBeLessThanOrEqual(
    viewportHeight,
  );
  expect(shortcutGap).toBeGreaterThanOrEqual(8);
  expect(shortcutGap).toBeLessThanOrEqual(10);
});

test("@main-mobile-compact fixed meeting actions appear until original start button is fully visible", async ({
  page,
}) => {
  await page.setViewportSize({ width: 378, height: 666 });
  await seedAuth(page);
  await mockMainDashboardApi(page);

  await page.goto("/main");
  await page.waitForFunction((): boolean => window.scrollY === 0);

  const originalActions = page.getByTestId("main-shortcuts-mobile-actions");
  const fixedActions = page.getByTestId("main-fixed-shortcuts-mobile-actions");
  const originalStartButton = page.getByTestId("main-original-start-button");
  const fixedStartButton = fixedActions.getByRole("button", {
    name: "회의 시작",
  });
  const fixedUploadButton = fixedActions.getByRole("button", {
    name: "회의 업로드",
  });

  await expect(fixedActions).toBeVisible();
  await expect(originalActions).not.toBeVisible();
  await expect(fixedUploadButton).toBeVisible();
  await expect(fixedStartButton).toBeVisible();
  await expect(page.getByRole("button", { name: "회의 업로드" })).toHaveCount(1);
  await expect(page.getByRole("button", { name: "회의 시작" })).toHaveCount(1);

  const initialOriginalStartBox = await originalStartButton.boundingBox();
  const initialBottomNavigationBox = await page
    .getByTestId("bottom-navigation")
    .boundingBox();

  expect(initialOriginalStartBox).not.toBeNull();
  expect(initialBottomNavigationBox).not.toBeNull();

  if (!initialOriginalStartBox || !initialBottomNavigationBox) {
    throw new Error("missing initial CTA visibility boxes on /main");
  }

  expect(initialOriginalStartBox.y + initialOriginalStartBox.height).toBeGreaterThan(
    initialBottomNavigationBox.y,
  );

  await page.evaluate((): void => {
    window.scrollTo(0, document.documentElement.scrollHeight);
  });
  await page.waitForFunction((): boolean => window.scrollY > 0);
  await expect(fixedActions).toHaveCount(0);
  await expect(originalActions).toBeVisible();
  await expect(page.getByRole("button", { name: "회의 업로드" })).toHaveCount(1);
  await expect(page.getByRole("button", { name: "회의 시작" })).toHaveCount(1);

  const finalOriginalStartBox = await originalStartButton.boundingBox();
  const finalBottomNavigationBox = await page
    .getByTestId("bottom-navigation")
    .boundingBox();

  expect(finalOriginalStartBox).not.toBeNull();
  expect(finalBottomNavigationBox).not.toBeNull();

  if (!finalOriginalStartBox || !finalBottomNavigationBox) {
    throw new Error("missing final CTA visibility boxes on /main");
  }

  expect(finalOriginalStartBox.y + finalOriginalStartBox.height).toBeLessThanOrEqual(
    finalBottomNavigationBox.y,
  );

  await page.evaluate((): void => {
    window.scrollTo(0, 0);
  });
  await page.waitForFunction((): boolean => window.scrollY === 0);
  await expect(fixedActions).toBeVisible();
  await expect(originalActions).not.toBeVisible();
  await expect(page.getByRole("button", { name: "회의 업로드" })).toHaveCount(1);
  await expect(page.getByRole("button", { name: "회의 시작" })).toHaveCount(1);
});

test("@main-mobile-compact desktop uses full viewport shell while keeping three recent previews", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1280, height: 900 });
  await seedAuth(page);
  await mockMainDashboardApi(page);

  await page.goto("/main");
  await expect(
    page.getByRole("button", { name: "회의(미팅·보고서) 양식만들기" }),
  ).toBeVisible();
  await expect(page.getByTestId("main-recent-meeting-item")).toHaveCount(3);

  const shellBox = await page.getByTestId("main-page-shell").boundingBox();
  const bottomNavigationBox = await page
    .getByTestId("bottom-navigation")
    .boundingBox();

  expect(shellBox).not.toBeNull();
  expect(bottomNavigationBox).not.toBeNull();

  if (!shellBox || !bottomNavigationBox) {
    throw new Error("missing full-width desktop layout boxes on /main");
  }

  expectBoxToFillViewport(shellBox, 1280);
  expectBoxToFillViewport(bottomNavigationBox, 1280);
});

test("@main-mobile-compact template CTA opens template management list", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  await seedAuth(page);
  await mockMainDashboardApi(page);

  await page.goto("/main");
  await page
    .getByRole("button", { name: "회의(미팅·보고서) 양식만들기" })
    .click();

  await expect(page).toHaveURL(/\/templates$/);
  await expect(page.getByRole("heading", { name: "회의 양식 관리" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "회의(보고) 양식" })).toBeVisible();
  await expect(page.getByRole("button", { name: "우리회사 회의 ( 보고 ) 양식 추가" })).toBeVisible();
  await expect(page.getByText("Default")).toBeVisible();
  await expect(page.getByText("Custom").first()).toBeVisible();
  await expect(page.getByTestId("bottom-navigation")).toBeVisible();
});

test("@main-responsive uses common page content max and logo header", async ({
  page,
}) => {
  await seedAuth(page);
  await mockMainDashboardApi(page);

  for (const viewport of [
    { width: 375, height: 812 },
    { width: 1440, height: 810 },
    { width: 1920, height: 1080 },
  ]) {
    await page.setViewportSize(viewport);
    await page.goto("/main");

    await expectFullBleedHeader(page);
    await expect(page.getByRole("img", { name: "Meeting Flow" })).toBeVisible();
    await expect(page.getByRole("heading", { name: /안녕하세요/ })).toBeVisible();
    await expectCenteredContent(page, "main-hero-content", viewport.width >= 1440 ? 896 : 360);
    await expectCenteredContent(page, "main-content-inner", viewport.width >= 1440 ? 896 : 360);
  }
});

test("@main-layout source contract for common app page primitives", async () => {
  const appPageLayout = readSource("components/layout/AppPageLayout.tsx");
  const header = readSource("components/layout/Header.tsx");
  const componentsBarrel = readSource("components/Components.tsx");
  const mainPage = readSource("pages/main/index.tsx");
  const figmaSkill = readSource("../.codex/skills/figma-to-tailwind/SKILL.md");

  expect(appPageLayout).toContain("AppPageShell");
  expect(appPageLayout).toContain("AppPageContent");
  expect(appPageLayout).toContain("AppPageHeader");
  expect(appPageLayout).toContain("max-w-[var(--app-content-max)]");
  expect(appPageLayout).toContain("px-[var(--app-page-padding)]");
  expect(appPageLayout).toContain("type AppPageHeaderVariant = 'navigation' | 'logo';");
  expect(appPageLayout).toContain("<header");
  expect(header).toContain("AppPageHeader");
  expect(componentsBarrel).toContain("./layout/AppPageLayout");
  expect(mainPage).toContain("AppPageHeader");
  expect(mainPage).toContain('variant="logo"');
  expect(mainPage).toContain("AppPageContent");
  expect(mainPage).not.toContain("w-[calc(100%-2.5rem)]");
  expect(figmaSkill).toContain("--app-content-max");
  expect(figmaSkill).toContain("--app-page-padding");
  expect(figmaSkill).toContain("full-bleed");
  expect(figmaSkill).toContain("logo header");
});

test("@main-mobile-compact full-width layout keeps content inset, template button, and nav background stable", async ({
  page,
}) => {
  const viewports = [
    { width: 360, height: 829 },
    { width: 378, height: 666 },
    { width: 430, height: 932 },
  ];

  await seedAuth(page);
  await mockMainDashboardApi(page);

  for (const viewport of viewports) {
    await page.setViewportSize(viewport);

    await page.goto("/main");

    const shell = page.getByTestId("main-page-shell");
    const bottomNavigation = page.getByTestId("bottom-navigation");
    await expect(shell).toBeVisible();
    await expect(shell).toHaveCSS("background-color", "rgb(248, 250, 252)");
    await expect(bottomNavigation).toHaveCSS("background-color", "rgb(255, 255, 255)");

    const shellBox = await shell.boundingBox();
    const bottomNavigationBox = await bottomNavigation.boundingBox();

    expect(shellBox).not.toBeNull();
    expect(bottomNavigationBox).not.toBeNull();

    if (!shellBox || !bottomNavigationBox) {
      throw new Error(`missing full-width layout boxes at ${viewport.width}px`);
    }

    expectBoxToFillViewport(shellBox, viewport.width);
    expectBoxToFillViewport(bottomNavigationBox, viewport.width);

    const alignedTargets = [
      page.getByTestId("main-credit-card"),
      page.getByRole("button", { name: "회의(미팅·보고서) 양식만들기" }),
      page.getByTestId("main-recent-heading"),
      page.getByTestId("main-chip-row"),
      page.getByTestId("main-recent-list"),
    ];
    const boxes = await Promise.all(
      alignedTargets.map(async (locator) => {
        await expect(locator).toBeVisible();
        return locator.boundingBox();
      }),
    );
    const shortcutsBox = await page
      .getByTestId("main-shortcuts-mobile-actions")
      .boundingBox();

    boxes.forEach((box) => expect(box).not.toBeNull());
    expect(shortcutsBox).not.toBeNull();

    if (boxes.some((box) => box === null) || !shortcutsBox) {
      throw new Error(`missing aligned layout box at ${viewport.width}px`);
    }

    const [creditBox, templateBox, headingBox, chipBox, listBox] =
      boxes as [
        NonNullable<Awaited<ReturnType<typeof alignedTargets[number]["boundingBox"]>>>,
        NonNullable<Awaited<ReturnType<typeof alignedTargets[number]["boundingBox"]>>>,
        NonNullable<Awaited<ReturnType<typeof alignedTargets[number]["boundingBox"]>>>,
        NonNullable<Awaited<ReturnType<typeof alignedTargets[number]["boundingBox"]>>>,
        NonNullable<Awaited<ReturnType<typeof alignedTargets[number]["boundingBox"]>>>,
      ];

    for (const box of [
      creditBox,
      templateBox,
      headingBox,
      chipBox,
      listBox,
      shortcutsBox,
    ]) {
      expectBoxToUseContentInset(box, viewport.width);
    }

    const contentBandBox = await page
      .getByTestId("main-content-band")
      .boundingBox();
    const contentBandExtensionBox = await page
      .getByTestId("main-content-band-extension")
      .boundingBox();
    expect(contentBandBox).not.toBeNull();
    expect(contentBandExtensionBox).not.toBeNull();

    if (!contentBandBox || !contentBandExtensionBox) {
      throw new Error(`missing content band box at ${viewport.width}px`);
    }

    expectBoxToFillViewport(contentBandExtensionBox, viewport.width);
    expect(
      Math.abs(contentBandExtensionBox.y - (contentBandBox.y + contentBandBox.height)),
    ).toBeLessThanOrEqual(1);
    expect(contentBandExtensionBox.y + contentBandExtensionBox.height).toBeGreaterThanOrEqual(
      bottomNavigationBox.y + bottomNavigationBox.height - 1,
    );

    expect(templateBox.y + templateBox.height).toBeLessThanOrEqual(
      contentBandBox.y + 22,
    );

    await expectLocatorToOwnViewportPoints(
      page.getByRole("button", { name: "회의(미팅·보고서) 양식만들기" }),
      [
        {
          label: "template button center",
          x: templateBox.x + templateBox.width / 2,
          y: templateBox.y + templateBox.height / 2,
        },
        {
          label: "template button bottom - 4px",
          x: templateBox.x + templateBox.width / 2,
          y: templateBox.y + templateBox.height - 4,
        },
        {
          label: "template button bottom - 1px",
          x: templateBox.x + templateBox.width / 2,
          y: templateBox.y + templateBox.height - 1,
        },
      ],
    );
    await expectLocatorToHaveOpaqueBackgroundPaint(
      page.getByRole("button", { name: "회의(미팅·보고서) 양식만들기" }),
    );

    await expect(page.getByRole("button", { name: "미플회의록" })).toHaveCount(0);
    await expect(page.getByRole("button", { name: "사업제안" })).toHaveCount(0);
    await expect(page.getByRole("button", { name: "아이디어노트" })).toHaveCount(0);

    const chipButtonBoxes = await Promise.all(
      ["전체", "마플회의록", "고객인터뷰"].map((name) =>
        page.getByRole("button", { name }).boundingBox(),
      ),
    );
    chipButtonBoxes.forEach((box) => expect(box).not.toBeNull());

    const chipY = chipButtonBoxes[0]?.y;
    if (chipY === undefined) {
      throw new Error(`missing chip boxes at ${viewport.width}px`);
    }

    for (const box of chipButtonBoxes) {
      if (!box) {
        throw new Error(`missing chip box at ${viewport.width}px`);
      }
      expect(Math.abs(box.y - chipY)).toBeLessThanOrEqual(1);
    }
  }
});

test("@main-mobile-compact categories come from API and filter recent meetings by template category", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 829 });
  await seedAuth(page);
  await mockMainDashboardApi(page);

  await page.goto("/main");

  await expect(page.getByRole("button", { name: "전체" })).toBeVisible();
  await expect(page.getByRole("button", { name: "마플회의록" })).toBeVisible();
  await expect(page.getByRole("button", { name: "고객인터뷰" })).toBeVisible();
  await expect(page.getByRole("button", { name: "미플회의록" })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "사업제안" })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "아이디어노트" })).toHaveCount(0);

  await page.getByRole("button", { name: "고객인터뷰" }).click();
  await expect(page.getByTestId("main-recent-meeting-item")).toHaveCount(1);
  await expect(page.getByText("두 번째 항목")).toBeVisible();
});

test("@main-mobile-compact empty API categories show guidance without mock chips", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 829 });
  await seedAuth(page);
  await mockMainDashboardApiWithoutCategories(page);

  await page.goto("/main");

  await expect(page.getByText("등록된 카테고리가 없습니다.")).toBeVisible();
  await expect(page.getByRole("button", { name: "전체" })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "미플회의록" })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "사업제안" })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "아이디어노트" })).toHaveCount(0);
  await expect(page.getByTestId("main-recent-meeting-item")).toHaveCount(3);
});

test("@main-mobile-compact short viewport can scroll shortcuts above bottom navigation", async ({
  page,
}) => {
  await page.setViewportSize({ width: 378, height: 666 });
  await seedAuth(page);
  await mockMainDashboardApi(page);

  await page.goto("/main");
  const originalStartButton = page.getByTestId("main-original-start-button");
  await originalStartButton.waitFor({ state: "attached" });
  await page.evaluate((): void => {
    window.scrollTo(0, document.documentElement.scrollHeight);
  });
  await page.waitForFunction((): boolean => window.scrollY > 0);
  await expect(page.getByTestId("main-shortcuts-mobile-actions")).toBeVisible();

  const startBox = await originalStartButton.boundingBox();
  const bottomNavigationBox = await page
    .getByTestId("bottom-navigation")
    .boundingBox();

  expect(startBox).not.toBeNull();
  expect(bottomNavigationBox).not.toBeNull();

  if (!startBox || !bottomNavigationBox) {
    throw new Error("missing shortcut or bottom navigation box on /main");
  }

  expect(startBox.y + startBox.height).toBeLessThanOrEqual(
    bottomNavigationBox.y - 8,
  );
});
