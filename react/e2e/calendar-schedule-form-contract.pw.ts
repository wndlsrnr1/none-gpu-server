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
    localStorage.setItem("accessToken", "calendar-form-token");
    localStorage.setItem("refreshToken", "calendar-form-refresh-token");
    localStorage.setItem(
      "user_info",
      JSON.stringify({
        id: "88",
        name: "일정 폼 테스터",
        email: "calendar-form@test.dev",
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

async function mockCalendarApi(page: Page): Promise<{
  createdRequests: unknown[];
  updatedRequests: unknown[];
  deletedIds: string[];
}> {
  const createdRequests: unknown[] = [];
  const updatedRequests: unknown[] = [];
  const deletedIds: string[] = [];
  const schedule = {
    id: 1,
    minutesId: null,
    minutesTitle: null,
    name: "개발 미팅",
    assignee: "홍길동",
    speaker: null,
    dueAt: "2026-04-12T16:00:00",
    originText: "내용입니다",
    utteredAt: null,
    createdAt: "2026-04-01T00:00:00.000Z",
  };

  await page.route("**/api/v1/**", async (route: Route) => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname;

    if (path.endsWith("/users/me/profile")) {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            id: 88,
            username: "일정 폼 테스터",
            email: "calendar-form@test.dev",
            phoneNumber: "010-8888-8888",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/calendars") && request.method() === "POST") {
      const payload = request.postDataJSON();
      createdRequests.push(payload);
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            ...schedule,
            ...payload,
            id: 99,
          },
        }),
      });
      return;
    }

    if (path.endsWith("/calendars") && request.method() === "GET") {
      const year = url.searchParams.get("year");
      const month = url.searchParams.get("month");
      const isApril = year === "2026" && month === "4";
      const listItem = {
        id: schedule.id,
        minutesId: schedule.minutesId,
        minutesTitle: schedule.minutesTitle,
        name: schedule.name,
        assignee: schedule.assignee,
        speaker: schedule.speaker,
        dueAt: schedule.dueAt,
        createdAt: schedule.createdAt,
      };

      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            count: isApril ? 1 : 0,
            next: null,
            previous: null,
            results: isApril ? [listItem] : [],
          },
        }),
      });
      return;
    }

    if (/\/calendars\/1$/.test(path) && request.method() === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: schedule,
        }),
      });
      return;
    }

    if (/\/calendars\/1$/.test(path) && request.method() === "PATCH") {
      const payload = request.postDataJSON();
      updatedRequests.push(payload);
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            ...schedule,
            ...payload,
          },
        }),
      });
      return;
    }

    if (/\/calendars\/1$/.test(path) && request.method() === "DELETE") {
      deletedIds.push("1");
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {},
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

  return { createdRequests, updatedRequests, deletedIds };
}

test("@calendar-schedule-form source contract keeps create/edit pages shared", async () => {
  const appRoutes = readSource("routes/AppRoutes.tsx");
  const bottomNavigationHiddenRoutes = readSource(
    "components/navigation/bottomNavigationHiddenRoutes.json",
  );
  const calendarPage = readSource("pages/calendar/CalendarPage.tsx");
  const createPage = readSource("pages/calendar/CalendarCreatePage.tsx");
  const editPage = readSource("pages/calendar/CalendarEditPage.tsx");
  const scheduleForm = readSource("pages/calendar/components/CalendarScheduleForm.tsx");

  expect(appRoutes).toContain('path="/calendar/new"');
  expect(appRoutes).toContain('path="/calendar/:id/edit"');
  expect(bottomNavigationHiddenRoutes).toContain('"path": "/calendar/new"');
  expect(bottomNavigationHiddenRoutes).toContain('"path": "/calendar/:id/edit"');
  expect(createPage).toContain("CalendarScheduleForm");
  expect(editPage).toContain("CalendarScheduleForm");
  expect(calendarPage).not.toContain("isScheduleFormOpen");
  expect(calendarPage).not.toContain("setIsScheduleFormOpen");
  expect(calendarPage).not.toContain("handleSaveSchedule");
  expect(calendarPage).toContain("navigate(`/calendar/new?date=${toDateKey(targetDate)}`)");
  expect(calendarPage).toContain("navigate(`/calendar/${schedule.id}/edit`)");
  expect(scheduleForm).toContain("AppPageContent");
  expect(scheduleForm).toContain("AppBottomActionBar");
  expect(scheduleForm).toContain("drop-down.svg");
  expect(scheduleForm).toContain("#2B7FFF");
  expect(scheduleForm).toContain("#EEF2F6");
  expect(scheduleForm).toContain("#E3E8EF");
  expect(scheduleForm).toContain("tracking-[-0.02em]");
  expect(scheduleForm).not.toContain("max-w-[22.5rem]");
});

test("@calendar-schedule-form create and edit routes use real navigation and API contracts", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await freezeCalendarDate(page);
  await seedAuth(page);
  const { createdRequests, updatedRequests, deletedIds } = await mockCalendarApi(page);

  await page.goto("/calendar");

  await page.getByRole("button", { name: "일정 추가" }).first().click();
  await expect(page).toHaveURL(/\/calendar\/new\?date=2026-04-21/);
  await expect(page.getByRole("heading", { name: "일정 생성" })).toBeVisible();
  await expect(page.getByPlaceholder("일정 주제 입력")).toBeVisible();
  await expect(page.getByPlaceholder("담당자 이름 입력")).toBeVisible();
  await expect(page.getByText("2026.04.21")).toBeVisible();
  await expect(page.getByText("오후 4:00")).toBeVisible();
  await expect(page.getByTestId("bottom-navigation")).toHaveCount(0);

  await page.getByLabel("일정 주제").fill("개발 미팅");
  await page.getByLabel("담당자").fill("홍길동");
  await page.locator("#calendar-schedule-date").fill("2026-04-12");
  await page.locator("#calendar-schedule-time").fill("16:00");
  await page.getByLabel("일정 내용").fill("내용입니다");
  await page.getByRole("button", { name: "저장" }).click();
  await expect(page).toHaveURL(/\/calendar$/);
  expect(createdRequests).toHaveLength(1);
  expect(createdRequests[0]).toMatchObject({
    name: "개발 미팅",
    assignee: "홍길동",
    originText: "내용입니다",
    dueAt: new Date("2026-04-12T16:00:00").toISOString(),
  });

  await page.goBack();
  await expect(page).toHaveURL(/\/calendar\/new\?date=2026-04-21/);
  await page.getByRole("button", { name: "취소" }).click();
  await expect(page).toHaveURL(/\/calendar$/);

  await page.getByRole("button", { name: /개발 미팅/ }).first().click();
  await expect(page).toHaveURL(/\/calendar\/1\/edit/);
  await expect(page.getByRole("heading", { name: "일정 수정" })).toBeVisible();
  await expect(page.locator("#calendar-schedule-title")).toHaveValue("개발 미팅");
  await expect(page.locator("#calendar-schedule-assignee")).toHaveValue("홍길동");
  await expect(page.locator("#calendar-schedule-content")).toHaveValue("내용입니다");
  await expect(page.getByText("2026.04.12")).toBeVisible();
  await expect(page.getByText("오후 4:00")).toBeVisible();
  await expect(page.getByTestId("bottom-navigation")).toHaveCount(0);

  await page.getByLabel("일정 주제").fill("수정된 미팅");
  await page.getByLabel("담당자").fill("김담당");
  await page.getByLabel("일정 내용").fill("수정 내용입니다");
  await page.getByRole("button", { name: "저장" }).click();
  await expect(page).toHaveURL(/\/calendar$/);
  expect(updatedRequests).toHaveLength(1);
  expect(updatedRequests[0]).toMatchObject({
    name: "수정된 미팅",
    assignee: "김담당",
    originText: "수정 내용입니다",
    dueAt: new Date("2026-04-12T16:00:00").toISOString(),
  });

  await page.goto("/calendar/1/edit");
  page.once("dialog", async (dialog) => {
    expect(dialog.message()).toContain("일정을 삭제하시겠습니까?");
    await dialog.accept();
  });
  await page.getByRole("button", { name: "일정 삭제" }).click();
  await expect(page).toHaveURL(/\/calendar$/);
  expect(deletedIds).toEqual(["1"]);
});
