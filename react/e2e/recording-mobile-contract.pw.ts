import { readFile } from "node:fs/promises";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { expect, Page, Route, test } from "@playwright/test";

const currentFilePath = fileURLToPath(import.meta.url);
const reactRoot = join(dirname(currentFilePath), "..");

async function readSource(relativePath: string): Promise<string> {
  return readFile(join(reactRoot, relativePath), "utf8");
}

async function seedRecordingEnvironment(page: Page): Promise<void> {
  await page.addInitScript(() => {
    localStorage.setItem("auth.storageMode", "local");
    localStorage.setItem("accessToken", "recording-contract-token");
    localStorage.setItem("refreshToken", "recording-contract-refresh");
    (window as Window & { __recordingWebSocketUrls?: string[] }).__recordingWebSocketUrls = [];

    class FakeMediaRecorder {
      stream: MediaStream;
      mimeType: string;
      state: "inactive" | "recording" = "inactive";
      ondataavailable: ((event: BlobEvent) => void) | null = null;
      onstop: (() => void) | null = null;
      private emitted = false;

      constructor(stream: MediaStream, options?: MediaRecorderOptions) {
        this.stream = stream;
        this.mimeType = options?.mimeType || "audio/webm";
      }

      static isTypeSupported(mimeType: string): boolean {
        return mimeType.includes("audio/webm");
      }

      start(): void {
        this.state = "recording";
      }

      stop(): void {
        if (!this.emitted && this.ondataavailable) {
          this.emitted = true;
          this.ondataavailable({
            data: new Blob(["recording-contract-fragment"], { type: this.mimeType }),
          } as BlobEvent);
        }
        this.state = "inactive";
        window.setTimeout(() => this.onstop?.(), 0);
      }
    }

    class FakeScriptProcessorNode {
      onaudioprocess: ((event: AudioProcessingEvent) => void) | null = null;
      connect(): void {}
      disconnect(): void {}

      emitLevel(level: number): void {
        const samples = new Float32Array(4096).fill(level);
        this.onaudioprocess?.({
          inputBuffer: {
            getChannelData: () => samples,
          },
        } as unknown as AudioProcessingEvent);
      }
    }

    class FakeAudioContext {
      sampleRate = 16000;
      state: AudioContextState = "running";
      destination = {};

      createMediaStreamSource(): { connect: (target: unknown) => void } {
        return { connect: (target: unknown) => void target };
      }

      createScriptProcessor(): FakeScriptProcessorNode {
        const processor = new FakeScriptProcessorNode();
        (window as Window & { __recordingTestProcessor?: FakeScriptProcessorNode }).__recordingTestProcessor = processor;
        return processor;
      }

      async close(): Promise<void> {
        this.state = "closed";
      }
    }

    class FakeWebSocket {
      static CONNECTING = 0;
      static OPEN = 1;
      static CLOSING = 2;
      static CLOSED = 3;

      readyState = FakeWebSocket.CONNECTING;
      onopen: (() => void) | null = null;
      onmessage: ((event: MessageEvent<string>) => void) | null = null;
      onclose: (() => void) | null = null;

      constructor(public url: string) {
        (window as Window & { __recordingWebSocketUrls?: string[] }).__recordingWebSocketUrls?.push(url);
        window.setTimeout(() => {
          this.readyState = FakeWebSocket.OPEN;
          this.onopen?.();
          if (!url.includes("recording-backup")) {
            this.onmessage?.(
              new MessageEvent("message", {
                data: JSON.stringify({ type: "config", useAudioWorklet: true }),
              }),
            );
          }
        }, 0);
      }

      send(data: string | ArrayBufferLike | Blob | ArrayBufferView): void {
        if (typeof data === "string" && data === "FINALIZE") {
          this.onmessage?.(
            new MessageEvent("message", {
              data: JSON.stringify({ type: "finalized" }),
            }),
          );
        }
      }

      close(): void {
        this.readyState = FakeWebSocket.CLOSED;
        this.onclose?.();
      }
    }

    Object.defineProperty(window, "AudioContext", {
      configurable: true,
      writable: true,
      value: FakeAudioContext,
    });
    Object.defineProperty(window, "webkitAudioContext", {
      configurable: true,
      writable: true,
      value: FakeAudioContext,
    });
    Object.defineProperty(window, "MediaRecorder", {
      configurable: true,
      writable: true,
      value: FakeMediaRecorder,
    });
    Object.defineProperty(window, "WebSocket", {
      configurable: true,
      writable: true,
      value: FakeWebSocket,
    });
    Object.defineProperty(navigator, "mediaDevices", {
      configurable: true,
      value: {
        getUserMedia: async () => new MediaStream(),
      },
    });
  });
}

async function mockRecordingApi(
  page: Page,
  grantRequests: unknown[] = [],
  templateResults = [
    {
      id: 701,
      name: "기본 회의록",
      description: "양식 설명입니다. 두 줄까지 노출됩니다.",
      prompt: "default prompt",
      icon: "default",
      isDefault: true,
      categoryName: "Custom",
      useMeetingOverview: true,
      useParticipants: true,
      useSummary: true,
      useMeetingContent: true,
      useDecisions: true,
      useFutureSchedule: true,
      tags: ["참석자", "요약", "안건"],
    },
    {
      id: 702,
      name: "프로젝트 회의",
      description: "프로젝트 논의에 맞는 회의록 양식입니다.",
      prompt: "project prompt",
      icon: "custom",
      isDefault: false,
      categoryName: "Custom",
      useParticipants: true,
      useMeetingContent: true,
      useDecisions: true,
      tags: ["참석자", "결정사항", "일정"],
    },
    ...Array.from({ length: 4 }).map((_, index) => {
      const templateNumber = index + 3;
      return {
        id: 700 + templateNumber,
        name: templateNumber === 6 ? "운영 회의" : `추가 회의 ${templateNumber}`,
        description: `추가 회의 ${templateNumber} 양식입니다.`,
        prompt: `extra prompt ${templateNumber}`,
        icon: "custom",
        isDefault: false,
        categoryName: "Custom",
        useParticipants: true,
        useMeetingContent: true,
        useDecisions: true,
        tags: ["참석자", "일정"],
      };
    }),
  ],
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
            id: 14,
            username: "recording-contract-user",
            email: "recording@test.dev",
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
            sessionId: 1414,
            backupWsUrl: "/ws/sessions/1414/recording-backup",
            recoveryMode: false,
          },
        }),
      });
      return;
    }

    if (path.endsWith("/stt/external-grants/realtime")) {
      grantRequests.push(JSON.parse(route.request().postData() ?? "{}"));
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          errorCode: null,
          errorMessage: null,
          body: {
            externalSttToken: "recording-realtime-grant",
            expiresAt: "2026-05-06T00:10:00Z",
            renewAfter: "2026-05-06T00:08:00Z",
          },
        }),
      });
      return;
    }

    if (path.endsWith("/templates")) {
      const requestedPage = Number(url.searchParams.get("page") ?? "0");
      const requestedSize = Number(url.searchParams.get("size") ?? "5");
      const startIndex = requestedPage * requestedSize;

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
            results: templateResults.slice(startIndex, startIndex + requestedSize),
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

test("@recording-mobile source contract follows copied Figma design", async () => {
  const recordingPage = await readSource("pages/meeting/recording/index.tsx");
  const visualizer = await readSource("pages/meeting/recording/components/RecordingVisualizer.tsx");
  const appPageLayout = await readSource("components/layout/AppPageLayout.tsx");
  const source = `${recordingPage}\n${visualizer}\n${appPageLayout}`;

  expect(recordingPage).toContain("AppPageShell");
  expect(recordingPage).toContain("#121926");
  expect(recordingPage).toContain('title="새 회의 기록"');
  expect(recordingPage).toContain('tone="dark"');
  expect(recordingPage).toContain('titleAlign="center"');
  expect(recordingPage).toContain('role="dialog"');
  expect(recordingPage).toContain("회의 취소");
  expect(recordingPage).toContain("max-w-[20.5rem]");
  expect(recordingPage).toContain("h-[3.4375rem]");
  expect(recordingPage).toContain("#F04438");
  expect(recordingPage).toContain("tracking-[-0.02em]");
  expect(appPageLayout).toContain("titleAlign?: AppPageHeaderTitleAlign");
  expect(appPageLayout).toContain("tone?: AppPageHeaderTone");
  expect(recordingPage).toContain("audioLevel");
  expect(recordingPage).toContain("onAudioLevel");
  expect(visualizer).toContain("/assets/recording/microphone.svg");
  expect(visualizer).toContain("/assets/recording/stop-square.svg");
  expect(visualizer).toContain("/assets/recording/meeting-flow-mark.svg");
  expect(visualizer).toContain("data-speaking");
  expect(visualizer).toContain("data-waveform-bar");
  expect(visualizer).toContain("#202939");
  expect(visualizer).toContain("#F04438");
  expect(source).toContain("h-[3.5rem]");
  expect(visualizer).toContain("w-[5rem]");
  expect(visualizer).toContain("h-[5rem]");
  expect(visualizer).toContain("rounded-[6.1875rem]");
  expect(visualizer).toContain("tracking-[-0.02em]");
  expect(visualizer).not.toContain("ThreeDOrb");
  expect(source).not.toMatch(/\[[^\]]*(?:[2-9]|\d{2,})px[^\]]*\]/);
});

test("@recording-mobile @template-selection idle and recording states match mobile design", async ({ page }) => {
  await seedRecordingEnvironment(page);
  await mockRecordingApi(page);
  await page.setViewportSize({ width: 375, height: 812 });

  await page.goto("/recording", { waitUntil: "domcontentloaded" });

  await expect(page.getByRole("heading", { name: "새 회의 기록" })).toBeVisible();
  await expect(page.getByText("대기중")).toBeVisible();
  await expect(page.getByText("회의 준비")).toBeVisible();
  await expect(page.getByText("버튼을 눌러 회의 기록을 시작하세요.")).toBeVisible();
  await expect(page.getByRole("button", { name: "회의 기록 시작" })).toBeVisible();
  await expect(page.getByRole("link", { name: "회의 기록" })).toHaveCount(0);

  const startButtonBox = await page.getByRole("button", { name: "회의 기록 시작" }).boundingBox();

  await page.getByRole("button", { name: "회의 기록 시작" }).click();

  await expect(page.getByText(/00:0/)).toBeVisible();
  await expect(page.getByTestId("recording-waveform")).toBeVisible();
  await expect(page.getByTestId("recording-waveform")).toHaveAttribute("data-speaking", "false");
  await page.evaluate(() => {
    (window as Window & { __recordingTestProcessor?: { emitLevel: (level: number) => void } })
      .__recordingTestProcessor?.emitLevel(0.7);
  });
  await expect(page.getByTestId("recording-waveform")).toHaveAttribute("data-speaking", "true");
  await expect(page.locator('[data-waveform-bar="active"]').first()).toHaveAttribute("data-active", "true");
  await expect(page.getByText("탭하여 회의 종료")).toBeVisible();
  await expect(page.getByText(".....")).toBeVisible();

  const waveformBox = await page.getByTestId("recording-waveform").boundingBox();
  const hintBox = await page.getByText("탭하여 회의 종료").boundingBox();
  const stopButtonBox = await page.getByRole("button", { name: "회의 종료" }).boundingBox();

  expect(startButtonBox).not.toBeNull();
  expect(waveformBox).not.toBeNull();
  expect(hintBox).not.toBeNull();
  expect(stopButtonBox).not.toBeNull();

  if (!startButtonBox || !waveformBox || !hintBox || !stopButtonBox) {
    throw new Error("recording mobile layout metrics missing");
  }

  expect(hintBox.y).toBeGreaterThan(waveformBox.y + waveformBox.height);
  expect(stopButtonBox.y).toBeGreaterThan(hintBox.y + hintBox.height);
  expect(Math.abs(stopButtonBox.y - startButtonBox.y)).toBeLessThanOrEqual(1);
  expect(Math.abs(stopButtonBox.width - startButtonBox.width)).toBeLessThanOrEqual(1);
  expect(Math.abs(stopButtonBox.height - startButtonBox.height)).toBeLessThanOrEqual(1);

  await page.getByRole("button", { name: "회의 종료" }).click();
  await expect(page).toHaveURL(/\/meeting\/template-selection$/);
  await expect(page.getByRole("heading", { name: "양식 선택" })).toBeVisible();
  await expect(page.getByText("어떤 형식으로 요약할까요?")).toBeVisible();
  await expect(page.getByText("회의 성격에 맞는 양식을 선택해주세요.")).toBeVisible();
  await expect(page.getByText("Default")).toBeVisible();
  await expect(page.getByText("Custom").first()).toBeVisible();
  await expect(page.getByRole("button", { name: "기본 회의록" })).toHaveAttribute("aria-pressed", "true");
  await expect(page.getByRole("button", { name: "프로젝트 회의" })).toHaveAttribute("aria-pressed", "false");
  await expect(page.getByRole("button", { name: "운영 회의" })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "1 페이지" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("button", { name: "2 페이지" })).toBeVisible();
  await expect(page.getByRole("button", { name: "3 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "5 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "6 페이지" })).toHaveCount(0);

  await page.getByRole("button", { name: "프로젝트 회의" }).click();
  await expect(page.getByRole("button", { name: "기본 회의록" })).toHaveAttribute("aria-pressed", "false");
  await expect(page.getByRole("button", { name: "프로젝트 회의" })).toHaveAttribute("aria-pressed", "true");
  await page.getByRole("button", { name: "다음 페이지" }).click();
  await expect(page.getByRole("button", { name: "운영 회의" })).toBeVisible();
  await page.getByRole("button", { name: "운영 회의" }).click();
  await expect(page.getByRole("button", { name: "운영 회의" })).toHaveAttribute("aria-pressed", "true");
  await expect(page.getByRole("button", { name: "다음 페이지" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "선택한 양식으로 회의기록 생성" })).toBeVisible();
  await expect(page.getByRole("link", { name: "회의 기록" })).toHaveCount(0);
});

test("@recording-mobile requests realtime grant before STT websocket connection", async ({ page }) => {
  const grantRequests: unknown[] = [];
  await seedRecordingEnvironment(page);
  await mockRecordingApi(page, grantRequests);
  await page.setViewportSize({ width: 375, height: 812 });

  await page.goto("/recording", { waitUntil: "domcontentloaded" });
  await page.getByRole("button", { name: "회의 기록 시작" }).click();
  await expect.poll(() => grantRequests.length).toBe(1);

  expect(grantRequests).toEqual([{ sessionId: 1414 }]);

  const websocketUrls = await page.evaluate(() =>
    (window as Window & { __recordingWebSocketUrls?: string[] }).__recordingWebSocketUrls ?? [],
  );
  const realtimeUrl = websocketUrls.find((url) => url.includes("/v2/ai/realtimestt"));

  expect(realtimeUrl).toBeDefined();
  expect(realtimeUrl).toContain("token=recording-realtime-grant");
  expect(realtimeUrl).not.toContain("accessToken=recording-contract-token");
});

test("@recording-mobile @template-selection keeps pagination visible with no templates", async ({ page }) => {
  await seedRecordingEnvironment(page);
  await mockRecordingApi(page, [], []);
  await page.setViewportSize({ width: 375, height: 812 });

  await page.goto("/recording", { waitUntil: "domcontentloaded" });
  await page.getByRole("button", { name: "회의 기록 시작" }).click();
  await page.getByRole("button", { name: "회의 종료" }).click();

  await expect(page).toHaveURL(/\/meeting\/template-selection$/);
  await expect(page.getByText("사용 가능한 양식이 없습니다.")).toBeVisible();
  await expect(page.getByRole("button", { name: "이전 페이지" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "1 페이지" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("button", { name: "다음 페이지" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "2 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "5 페이지, 사용할 수 없음" })).toBeDisabled();
  await expect(page.getByRole("button", { name: "선택한 양식으로 회의기록 생성" })).toBeDisabled();
});

test("@recording-mobile cancel modal follows copied Figma interaction", async ({ page }) => {
  await seedRecordingEnvironment(page);
  await mockRecordingApi(page);
  await page.setViewportSize({ width: 375, height: 812 });

  await page.goto("/recording", { waitUntil: "domcontentloaded" });

  await page.getByRole("button", { name: "뒤로가기" }).click();

  await expect(page.getByRole("dialog", { name: "회의 취소" })).toBeVisible();
  await expect(page.getByText("회의를 취소하시겠습니까?")).toBeVisible();
  await expect(page.getByText("저장되지 않은 데이터는 사라집니다.")).toBeVisible();
  await expect(page.getByRole("button", { name: "닫기" })).toBeVisible();
  await expect(page.getByRole("button", { name: "회의 취소" })).toBeVisible();

  await page.getByRole("button", { name: "닫기" }).click();
  await expect(page.getByRole("dialog", { name: "회의 취소" })).toHaveCount(0);
  await expect(page).toHaveURL(/\/recording$/);

  await page.getByRole("button", { name: "뒤로가기" }).click();
  await page.getByRole("dialog", { name: "회의 취소" }).getByRole("button", { name: "회의 취소" }).click();

  await expect(page).toHaveURL(/\/main$/);
});
