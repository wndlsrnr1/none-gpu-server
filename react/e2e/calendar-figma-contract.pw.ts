import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { expect, Page, Route, test } from "@playwright/test";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

const readSource = (relativePath: string): string =>
  readFileSync(join(reactRoot, relativePath), "utf8");

async function seedAuth(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "calendar-figma-token");
    localStorage.setItem("refreshToken", "calendar-figma-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "77",
        name: "캘린더 테스터",
        email: "calendar-figma@test.dev",
      }),
    );
  });
}

async function freezeCalendarDate(page: Page): Promise<void> {
  await page.addInitScript(`
    {
      const fixedTime = new Date("2026-04-21T09:00:00+09:00").getTime();
      const RealDate = Date;
      class FixedDate extends RealDate {
        constructor(...args) {
          if (args.length === 0) {
            super(fixedTime);
          } else {
            super(...args);
          }
        }

        static now() {
          return fixedTime;
        }
      }
      FixedDate.UTC = RealDate.UTC;
      FixedDate.parse = RealDate.parse;
      window.Date = FixedDate;
    }
  `);
}

async function mockCalendarApi(page: Page): Promise<void> {
  const aprilSchedules = [
    { id: 1, name: "박경영미팅", dueAt: "2026-04-01T08:00:00" },
    { id: 2, name: "박경영미팅", dueAt: "2026-04-01T08:00:00" },
    { id: 3, name: "박경영미팅", dueAt: "2026-04-04T08:00:00" },
    { id: 4, name: "박경영미팅", dueAt: "2026-04-13T08:00:00" },
    { id: 5, name: "박경영미팅", dueAt: "2026-04-13T09:00:00" },
    { id: 6, name: "박경영미팅", dueAt: "2026-04-13T10:00:00" },
    { id: 7, name: "박경영미팅", dueAt: "2026-04-19T08:00:00" },
    { id: 8, name: "박경영미팅", dueAt: "2026-04-21T08:00:00" },
    { id: 9, name: "박경영미팅", dueAt: "2026-04-21T08:00:00" },
    { id: 10, name: "박경영미팅", dueAt: "2026-04-22T08:00:00" },
  ].map((schedule) => ({
    ...schedule,
    minutesId: null,
    minutesTitle: null,
    assignee: null,
    speaker: null,
    createdAt: "2026-04-01T00:00:00.000Z",
  }));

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
            id: 77,
            username: "캘린더 테스터",
            email: "calendar-figma@test.dev",
            phoneNumber: "010-7777-7777",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/calendars")) {
      const year = url.searchParams.get("year");
      const month = url.searchParams.get("month");
      const isApril = year === "2026" && month === "4";

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: isApril ? 23 : 0,
            next: null,
            previous: null,
            results: isApril ? aprilSchedules : [],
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

test("@calendar-figma source contract keeps copied Figma structure and shared page primitives", async () => {
  const calendarPage = readSource("pages/calendar/CalendarPage.tsx");
  const appPageLayout = readSource("components/layout/AppPageLayout.tsx");
  const bottomNavigation = readSource("components/navigation/BottomNavigation.tsx");

  expect(calendarPage).toContain("AppPageHeader");
  expect(calendarPage).toContain("AppPageContent");
  expect(calendarPage).toContain("AppPageShell");
  expect(calendarPage).not.toContain("import { Header");
  expect(calendarPage).not.toContain("max-w-[22.5rem]");
  expect(calendarPage).toContain('title="주요 일정"');
  expect(calendarPage).toContain("showBackButton={false}");
  expect(calendarPage).toContain("월간");
  expect(calendarPage).toContain("주간");
  expect(calendarPage).toContain("일정 추가");
  expect(calendarPage).toContain("{visibleEventCount}개의 이벤트");
  expect(calendarPage).toContain("#F8FAFC");
  expect(calendarPage).toContain("#EEF2F6");
  expect(calendarPage).toContain("#E3E8EF");
  expect(calendarPage).toContain("#2B7FFF");
  expect(calendarPage).toContain("rounded-[0.375rem] bg-[#2B7FFF]");
  expect(calendarPage).toContain("0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08)");
  expect(calendarPage).toContain("isActiveSelectedDate ? 'bg-white' : 'bg-[#2B7FFF]'");
  expect(calendarPage).toContain("aria-pressed={isActiveSelectedDate}");
  expect(calendarPage).not.toContain("Modal isOpen={isMonthPickerOpen}");
  expect(calendarPage).toContain('role="dialog"');
  expect(calendarPage).toContain('aria-modal="true"');
  expect(calendarPage).toContain("max-w-[20.5rem]");
  expect(calendarPage).toContain("data-testid=\"calendar-month-picker-overlay\"");
  expect(calendarPage).toContain("tracking-[-0.02em]");
  expect(calendarPage).toContain("/assets/calendar");
  expect(calendarPage).toContain("chevron-left.svg");
  expect(calendarPage).toContain("chevron-right.svg");
  expect(calendarPage).toContain("plus.svg");
  expect(appPageLayout).toContain("showBackButton?: boolean");
  expect(bottomNavigation).toContain("bg-current");
  expect(bottomNavigation).toContain("mask:");
});

test("@calendar-figma monthly, weekly, and selected empty states follow mobile design", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await freezeCalendarDate(page);
  await seedAuth(page);
  await mockCalendarApi(page);

  await page.goto("/calendar");

  await expect(page.getByRole("heading", { name: "주요 일정" })).toBeVisible();
  await expect(page.getByRole("button", { name: "월간" })).toBeVisible();
  await expect(page.getByRole("button", { name: "주간" })).toBeVisible();
  await expect(page.getByRole("button", { name: "일정 추가" }).first()).toBeVisible();
  await expect(page.getByText("2026년 4월").first()).toBeVisible();
  await expect(page.getByText("23개의 이벤트")).toBeVisible();
  await expect(page.getByText("4월 1일 (수)")).toBeVisible();
  await expect(page.getByText("박경영미팅").first()).toBeVisible();

  await page.getByRole("button", { name: "2026년 4월" }).click();
  const monthPickerDialog = page.getByRole("dialog", { name: "날짜 선택" });
  await expect(monthPickerDialog).toBeVisible();

  const selectedMonthButton = monthPickerDialog.getByRole("button", { name: "4월" });
  await expect(selectedMonthButton).toHaveAttribute("aria-pressed", "true");
  await expect.poll(async () => selectedMonthButton.evaluate((element) => getComputedStyle(element).backgroundColor)).toBe("rgb(43, 127, 255)");

  await monthPickerDialog.getByRole("button", { name: "닫기" }).click();
  await expect(monthPickerDialog).toHaveCount(0);

  await page.getByRole("button", { name: "2026년 4월" }).click();
  await expect(page.getByRole("dialog", { name: "날짜 선택" })).toBeVisible();
  await page.getByTestId("calendar-month-picker-overlay").click({ position: { x: 4, y: 4 } });
  await expect(page.getByRole("dialog", { name: "날짜 선택" })).toHaveCount(0);

  await page.getByRole("button", { name: "2026년 4월" }).click();
  await page.getByRole("dialog", { name: "날짜 선택" }).getByRole("button", { name: "5월" }).click();
  await expect(page.getByText("2026년 5월").first()).toBeVisible();
  await page.getByRole("button", { name: "이전 기간" }).click();
  await expect(page.getByText("2026년 4월").first()).toBeVisible();

  await page.getByRole("button", { name: "주간" }).click();
  await expect(page.getByText(/2026\.04\.\d{2} ~ 2026\.04\.\d{2}/).first()).toBeVisible();
  await expect(page.getByText("4개의 이벤트")).toBeVisible();
  await expect(page.getByText("4월 21일 (화)")).toBeVisible();

  const weeklyActiveDay = page.getByRole("button", { name: "21" });
  await expect(weeklyActiveDay).toHaveAttribute("aria-pressed", "true");
  await expect.poll(async () => weeklyActiveDay.evaluate((element) => getComputedStyle(element).backgroundColor)).toBe("rgb(43, 127, 255)");

  const weeklyActiveDayDotColor = await weeklyActiveDay
    .locator("span")
    .nth(1)
    .locator("span")
    .first()
    .evaluate((element) => getComputedStyle(element).backgroundColor);
  expect(weeklyActiveDayDotColor).toBe("rgb(255, 255, 255)");
  await expect(page.getByText("4개의 이벤트")).toBeVisible();

  await page.getByRole("button", { name: "월간" }).click();
  const softSelectedDay = page.getByRole("button", { name: "21" });
  const softSelectedDayBubbleColor = await softSelectedDay
    .locator("span")
    .first()
    .evaluate((element) => getComputedStyle(element).backgroundColor);
  expect(softSelectedDayBubbleColor).toBe("rgb(234, 242, 255)");

  const activeDay = page.getByRole("button", { name: "13" });
  await activeDay.click();
  await expect(activeDay).toHaveAttribute("aria-pressed", "true");

  await expect.poll(async () => activeDay.evaluate((element) => getComputedStyle(element).backgroundColor)).toBe("rgb(43, 127, 255)");

  const activeDayDotColor = await activeDay
    .locator("span")
    .nth(1)
    .locator("span")
    .first()
    .evaluate((element) => getComputedStyle(element).backgroundColor);
  expect(activeDayDotColor).toBe("rgb(255, 255, 255)");

  await page.getByRole("button", { name: "12" }).click();
  await expect(page.getByText("2026년 4월 12일")).toBeVisible();
  await expect(page.getByText("0개의 이벤트")).toBeVisible();
  await expect(page.getByText("일정이 없습니다.")).toBeVisible();

  const bottomNavigationBox = await page.getByTestId("bottom-navigation").boundingBox();
  const emptyActionBox = await page.getByRole("button", { name: "일정 추가" }).last().boundingBox();

  expect(bottomNavigationBox).not.toBeNull();
  expect(emptyActionBox).not.toBeNull();

  if (!bottomNavigationBox || !emptyActionBox) {
    throw new Error("missing calendar empty action or bottom navigation box");
  }

  expect(emptyActionBox.y + emptyActionBox.height).toBeLessThan(bottomNavigationBox.y);
});
