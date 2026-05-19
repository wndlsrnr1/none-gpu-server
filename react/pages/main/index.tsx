import React from "react";
import { useNavigate } from "react-router";
import { useAuth } from "../../auth/AuthProvider";
import { useDashboard } from "../../hooks/useDashboard";
import { useMeetings } from "../../hooks/useMeetings";
import { useTemplateCategories } from "../../hooks/useTemplateCategories";
import { Meeting, Template, TemplateCategory } from "../../types";
import { AppPageContent, AppPageHeader, AppPageShell } from "../../components/Components";

interface MainPageProps {
  onFileSelect: (file: File) => void;
}

const FREE_MINUTES = 300;
const RECENT_MEETING_PREVIEW_COUNT = 3;
const MAIN_ASSET_BASE_PATH = "/assets/main";

function formatCreditMinutes(totalMinutes: number): string {
  const safeMinutes = Math.max(0, Math.floor(totalMinutes));
  const hours = Math.floor(safeMinutes / 60);
  const minutes = safeMinutes % 60;

  return `${hours}시간 ${minutes}분`;
}

function formatMeetingDate(date: string): string {
  const parsed = new Date(date);

  if (Number.isNaN(parsed.getTime())) {
    return String(date);
  }

  return new Intl.DateTimeFormat("sv-SE", {
    timeZone: "Asia/Seoul",
  }).format(parsed);
}

export const MainPage: React.FC<MainPageProps> = ({ onFileSelect }) => {
  const navigate = useNavigate();
  const fileInputRef = React.useRef<HTMLInputElement>(null);
  const mainShellRef = React.useRef<HTMLElement>(null);
  const originalStartButtonRef = React.useRef<HTMLButtonElement>(null);
  const [shouldShowFixedActions, setShouldShowFixedActions] =
    React.useState<boolean>(true);
  const [selectedCategoryId, setSelectedCategoryId] =
    React.useState<number | null>(null);
  const { user } = useAuth();
  const { wallet, isWalletLoading, templates = [] } = useDashboard();
  const { meetings } = useMeetings();
  const {
    categories,
    isLoading: isCategoriesLoading,
    error: categoriesError,
  } = useTemplateCategories();
  const creditMinutes = wallet?.creditBalance ?? 0;
  const progressPercentage = isWalletLoading
    ? 0
    : Math.min((creditMinutes / FREE_MINUTES) * 100, 100);
  const hasCategories = categories.length > 0;
  const hasSelectedCategory = categories.some(
    (category: TemplateCategory): boolean => category.id === selectedCategoryId,
  );
  const effectiveSelectedCategoryId =
    hasSelectedCategory && selectedCategoryId !== null ? selectedCategoryId : null;
  const selectedCategoryTemplateNames = new Set(
    templates
      .filter(
        (template: Template): boolean =>
          Number(template.categoryId) === effectiveSelectedCategoryId,
      )
      .map((template: Template): string => template.name),
  );
  const filteredMeetings: Meeting[] = (
    effectiveSelectedCategoryId === null
      ? meetings
      : meetings.filter((meeting: Meeting): boolean =>
          selectedCategoryTemplateNames.has(meeting.templateName ?? ""),
        )
  ).slice(0, RECENT_MEETING_PREVIEW_COUNT);
  const displayName = user?.name?.trim() || "사용자";

  React.useLayoutEffect((): (() => void) => {
    let animationFrameId = 0;

    const queueVisibilityUpdate = (): void => {
      if (animationFrameId) {
        cancelAnimationFrame(animationFrameId);
      }

      animationFrameId = requestAnimationFrame((): void => {
        const originalStartButton = originalStartButtonRef.current;

        if (!originalStartButton) {
          setShouldShowFixedActions(true);
          return;
        }

        const visualViewport = window.visualViewport;
        const viewportTop = visualViewport?.offsetTop ?? 0;
        let visibleBottom =
          visualViewport === undefined
            ? window.innerHeight
            : visualViewport.offsetTop + visualViewport.height;
        const bottomNavigation = document.querySelector<HTMLElement>(
          'nav[aria-label="하단 내비게이션"]',
        );
        const bottomNavigationBox = bottomNavigation?.getBoundingClientRect();

        if (bottomNavigationBox) {
          visibleBottom = Math.min(visibleBottom, bottomNavigationBox.top);
        }

        const originalStartButtonBox = originalStartButton.getBoundingClientRect();
        const isOriginalStartButtonFullyVisible =
          originalStartButtonBox.top >= viewportTop &&
          originalStartButtonBox.bottom <= visibleBottom;

        setShouldShowFixedActions(!isOriginalStartButtonFullyVisible);
      });
    };
    const resizeObserver =
      typeof ResizeObserver === "undefined"
        ? null
        : new ResizeObserver(queueVisibilityUpdate);

    queueVisibilityUpdate();
    window.addEventListener("scroll", queueVisibilityUpdate, { passive: true });
    window.addEventListener("resize", queueVisibilityUpdate);
    window.visualViewport?.addEventListener("scroll", queueVisibilityUpdate, {
      passive: true,
    });
    window.visualViewport?.addEventListener("resize", queueVisibilityUpdate);
    resizeObserver?.observe(mainShellRef.current ?? document.body);

    return (): void => {
      if (animationFrameId) {
        cancelAnimationFrame(animationFrameId);
      }

      window.removeEventListener("scroll", queueVisibilityUpdate);
      window.removeEventListener("resize", queueVisibilityUpdate);
      window.visualViewport?.removeEventListener("scroll", queueVisibilityUpdate);
      window.visualViewport?.removeEventListener("resize", queueVisibilityUpdate);
      resizeObserver?.disconnect();
    };
  }, []);

  return (
    <AppPageShell className="font-sans text-[#121926]">
      <input
        ref={fileInputRef}
        type="file"
        className="hidden"
        accept="audio/*,video/*"
        onChange={(event: React.ChangeEvent<HTMLInputElement>): void => {
          const file = event.target.files?.[0];

          if (file) {
            onFileSelect(file);
          }

          event.target.value = "";
        }}
      />

      <main
        ref={mainShellRef}
        data-testid="main-page-shell"
        className="relative isolate flex min-h-screen w-full flex-col overflow-x-hidden bg-[#F8FAFC] pb-[4.6875rem]"
      >
        <div
          aria-hidden="true"
          className="absolute inset-x-0 top-0 z-0 h-[18rem] bg-[linear-gradient(143.96deg,#009DFF_6.26%,#5661FF_65.39%)]"
        />

        <AppPageHeader variant="logo" className="relative z-20 h-[3.5rem]" />

        <section className="relative z-20 flex h-[14.5rem] w-full flex-col items-center gap-[1.125rem] pt-5">
          <AppPageContent
            data-testid="main-hero-content"
            className="relative z-10 flex flex-col gap-[1.125rem] px-[var(--app-page-padding)]"
          >
            <img
              src={`${MAIN_ASSET_BASE_PATH}/main-watermark.svg`}
              alt=""
              aria-hidden="true"
              className="pointer-events-none absolute right-[1.375rem] top-[-1.5rem] h-[7.5rem] w-[6.1875rem]"
            />

            <div className="relative z-10 flex w-full flex-col gap-[0.4375rem]">
              <h1 className="text-[1.375rem] font-semibold leading-[1.28] tracking-[-0.02em] text-white">
                안녕하세요, {displayName}님
              </h1>
              <p className="text-sm font-normal leading-[1.28] tracking-[-0.02em] text-white/70">
                오늘의 회의를 기록해보세요.
              </p>
            </div>

            <div className="relative z-30 flex w-full flex-col gap-2.5">
            <section
              data-testid="main-credit-card"
              className="flex h-[6.0625rem] w-full flex-col justify-center gap-[0.875rem] rounded-xl bg-white px-4 pb-2.5 pt-4 shadow-[0_12px_16px_-4px_rgba(16,24,40,0.08),0_4px_6px_-2px_rgba(16,24,40,0.03)]"
            >
              <div className="flex h-[3.1875rem] w-full items-center gap-[0.3125rem]">
                <div className="min-w-0 flex-1">
                  <p className="mb-[0.3125rem] text-xs font-medium leading-[1.28] tracking-[-0.02em] text-[#121926]/80">
                    남은 이용 시간
                  </p>
                  <div className="flex min-w-0 items-end gap-2">
                    <strong className="whitespace-nowrap text-2xl font-bold leading-[1.28] tracking-[-0.02em] text-[#121926]">
                      {formatCreditMinutes(creditMinutes)}
                    </strong>
                    <span className="pb-[0.1875rem] text-sm font-medium leading-[1.5] tracking-[-0.02em] text-[#9AA4B2]">
                      /5시간 무료
                    </span>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={(): void => navigate("/credit/purchase")}
                  className="flex h-[2.375rem] w-[3.875rem] shrink-0 items-center justify-center rounded-full bg-[#EAF2FF] text-[1.0625rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#2B7FFF] transition active:scale-95"
                >
                  충전
                </button>
              </div>

              <div className="h-1.5 w-full overflow-hidden rounded-full bg-[#CDD5DF]">
                <div
                  className="h-full rounded-full bg-[#2B7FFF]"
                  style={{ width: `${progressPercentage}%` }}
                />
              </div>
            </section>

            <button
              type="button"
              onClick={(): void => navigate("/templates")}
              className="relative z-30 flex h-[3.25rem] w-full items-center justify-center gap-2.5 rounded-xl border-2 border-white bg-[#2B7FFF] px-3.5 text-[0.9375rem] font-semibold leading-[1.5] tracking-[-0.02em] text-white shadow-[0_12px_16px_-4px_rgba(43,127,255,0.1),0_4px_6px_-2px_rgba(16,24,40,0.03)] transition active:scale-[0.99]"
              style={{
                background:
                  "linear-gradient(180deg, rgba(255,255,255,0.2) 0%, rgba(255,255,255,0) 100%), #2B7FFF",
              }}
            >
              <img
                src={`${MAIN_ASSET_BASE_PATH}/template-document.svg`}
                alt=""
                aria-hidden="true"
                className="h-6 w-6"
              />
              회의(미팅·보고서) 양식만들기
            </button>
            </div>
          </AppPageContent>
        </section>

        <section
          data-testid="main-content-band"
          className="relative z-0 flex flex-1 flex-col items-center gap-3 bg-[#F8FAFC] pb-[4.6667rem] pt-[1.9375rem] shadow-[0_20px_24px_-4px_rgba(16,24,40,0.08),0_8px_8px_-4px_rgba(16,24,40,0.03)]"
        >
          <div
            aria-hidden="true"
            data-testid="main-content-band-extension"
            className="pointer-events-none absolute inset-x-0 top-full h-[4.6875rem] bg-[#F8FAFC]"
          />

          <AppPageContent
            data-testid="main-content-inner"
            className="flex flex-1 flex-col gap-3 px-[var(--app-page-padding)]"
          >
          <div
            data-testid="main-recent-heading"
            className="w-full"
          >
            <h2 className="text-[0.9375rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#364152]">
              최근 회의
            </h2>
          </div>

          <div
            data-testid="main-chip-row"
            className="no-scrollbar flex min-h-[1.875rem] w-full flex-nowrap items-center gap-1.5 overflow-x-auto"
          >
            {isCategoriesLoading ? (
              <p className="text-sm font-medium leading-[1.28] tracking-[-0.02em] text-[#9AA4B2]">
                카테고리를 불러오는 중입니다.
              </p>
            ) : categoriesError ? (
              <p className="text-sm font-medium leading-[1.28] tracking-[-0.02em] text-[#9AA4B2]">
                카테고리를 불러오지 못했습니다.
              </p>
            ) : hasCategories ? (
              <>
                <button
                  type="button"
                  onClick={(): void => setSelectedCategoryId(null)}
                  className={`flex h-[1.875rem] w-12 shrink-0 items-center justify-center rounded-full px-3 text-sm font-medium leading-[1.28] tracking-[-0.02em] transition active:scale-95 ${
                    effectiveSelectedCategoryId === null
                      ? "bg-[#2B7FFF] text-white"
                      : "border border-[#E3E8EF] bg-white text-[#364152]"
                  }`}
                >
                  전체
                </button>
                {categories.map(
                  (category: TemplateCategory): React.ReactElement => {
                    const isSelected = effectiveSelectedCategoryId === category.id;

                    return (
                      <button
                        key={category.id}
                        type="button"
                        onClick={(): void => setSelectedCategoryId(category.id)}
                        className={`flex h-[1.875rem] shrink-0 items-center justify-center whitespace-nowrap rounded-full px-3 text-sm font-medium leading-[1.28] tracking-[-0.02em] transition active:scale-95 ${
                          isSelected
                            ? "bg-[#2B7FFF] text-white"
                            : "border border-[#E3E8EF] bg-white text-[#364152]"
                        }`}
                      >
                        {category.name}
                      </button>
                    );
                  },
                )}
              </>
            ) : (
              <p className="text-sm font-medium leading-[1.28] tracking-[-0.02em] text-[#9AA4B2]">
                등록된 카테고리가 없습니다.
              </p>
            )}
          </div>

          <div
            data-testid="main-recent-list"
            className="flex min-h-[4rem] w-full flex-col gap-2.5"
          >
            {filteredMeetings.length > 0 ? (
              filteredMeetings.map(
                (meeting: Meeting): React.ReactElement => (
                  <button
                    key={meeting.id}
                    type="button"
                    data-testid="main-recent-meeting-item"
                    onClick={(): void => navigate(`/meetings/detail/${meeting.id}`)}
                    className="flex h-16 w-full items-start gap-3 rounded-xl border border-[#EEF2F6] bg-white px-4 py-3 text-left shadow-[0_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
                  >
                    <img
                      src={`${MAIN_ASSET_BASE_PATH}/recent-file.svg`}
                      alt=""
                      aria-hidden="true"
                      className="h-8 w-8 shrink-0"
                    />
                    <span className="flex min-w-0 flex-1 flex-col justify-center gap-1.5">
                      <span className="block truncate text-[0.9375rem] font-medium leading-[1.28] tracking-[-0.02em] text-[#4B5565]">
                        {meeting.title}
                      </span>
                      <span className="text-xs font-normal leading-[1.28] tracking-[-0.02em] text-[#9AA4B2]">
                        {formatMeetingDate(meeting.meetingAt ?? meeting.date)}
                      </span>
                    </span>
                  </button>
                ),
              )
            ) : (
              <div className="flex h-16 w-full items-center justify-center rounded-xl border border-dashed border-[#CDD5DF] bg-white text-sm font-medium text-[#9AA4B2]">
                최근 회의가 없습니다.
              </div>
            )}
          </div>

          <div
            aria-hidden={shouldShowFixedActions}
            data-testid="main-shortcuts-mobile-actions"
            className={`flex h-[7.3125rem] w-full scroll-mb-[5.5rem] flex-col justify-end gap-2 ${
              shouldShowFixedActions ? "invisible pointer-events-none" : ""
            }`}
          >
            <button
              data-testid="main-original-upload-button"
              type="button"
              onClick={(): void => fileInputRef.current?.click()}
              className="flex h-[3.375rem] w-full items-center justify-center gap-2.5 rounded-xl bg-[#EAF2FF] px-3.5 text-[1.0625rem] font-medium leading-[1.28] tracking-[-0.02em] text-[#2B7FFF] transition active:scale-[0.99]"
            >
              <img
                src={`${MAIN_ASSET_BASE_PATH}/upload.svg`}
                alt=""
                aria-hidden="true"
                className="h-5 w-5"
              />
              회의 업로드
            </button>
            <button
              ref={originalStartButtonRef}
              data-testid="main-original-start-button"
              type="button"
              onClick={(): void => navigate("/recording")}
              className="flex h-[3.4375rem] w-full items-center justify-center gap-2.5 rounded-xl bg-[linear-gradient(180deg,#009DFF_0%,#5661FF_100%)] px-3.5 text-lg font-semibold leading-[1.28] tracking-[-0.02em] text-white transition active:scale-[0.99]"
            >
              <img
                src={`${MAIN_ASSET_BASE_PATH}/plus.svg`}
                alt=""
                aria-hidden="true"
                className="h-5 w-5"
              />
              회의 시작
            </button>
          </div>
          </AppPageContent>
        </section>

        {shouldShowFixedActions && (
          <div
            data-testid="main-fixed-shortcuts-mobile-actions"
            className="pointer-events-none fixed inset-x-0 bottom-[5.1875rem] z-40"
          >
            <AppPageContent className="pointer-events-auto flex h-[7.3125rem] flex-col justify-end gap-2 px-[var(--app-page-padding)]">
              <button
                data-testid="main-fixed-upload-button"
                type="button"
                onClick={(): void => fileInputRef.current?.click()}
                className="flex h-[3.375rem] w-full items-center justify-center gap-2.5 rounded-xl bg-[#EAF2FF] px-3.5 text-[1.0625rem] font-medium leading-[1.28] tracking-[-0.02em] text-[#2B7FFF] transition active:scale-[0.99]"
              >
                <img
                  src={`${MAIN_ASSET_BASE_PATH}/upload.svg`}
                  alt=""
                  aria-hidden="true"
                  className="h-5 w-5"
                />
                회의 업로드
              </button>
              <button
                data-testid="main-fixed-start-button"
                type="button"
                onClick={(): void => navigate("/recording")}
                className="flex h-[3.4375rem] w-full items-center justify-center gap-2.5 rounded-xl bg-[linear-gradient(180deg,#009DFF_0%,#5661FF_100%)] px-3.5 text-lg font-semibold leading-[1.28] tracking-[-0.02em] text-white transition active:scale-[0.99]"
              >
                <img
                  src={`${MAIN_ASSET_BASE_PATH}/plus.svg`}
                  alt=""
                  aria-hidden="true"
                  className="h-5 w-5"
                />
                회의 시작
              </button>
            </AppPageContent>
          </div>
        )}
      </main>
    </AppPageShell>
  );
};
