import React from "react";
import { matchPath, NavLink, useLocation } from "react-router-dom";
import hiddenRoutes from "./bottomNavigationHiddenRoutes.json";

interface BottomNavigationItem {
  label: string;
  to: string;
  iconPath: string;
}

interface BottomNavigationHiddenRoute {
  verbose: string;
  path: string;
}

const MAIN_ASSET_BASE_PATH = "/assets/main";

const bottomNavigationItems: BottomNavigationItem[] = [
  {
    label: "홈",
    to: "/main",
    iconPath: `${MAIN_ASSET_BASE_PATH}/nav-home.svg`,
  },
  {
    label: "공지/요청",
    to: "/notice",
    iconPath: `${MAIN_ASSET_BASE_PATH}/nav-notice.svg`,
  },
  {
    label: "회의 기록",
    to: "/records",
    iconPath: `${MAIN_ASSET_BASE_PATH}/nav-records.svg`,
  },
  {
    label: "주요 일정",
    to: "/calendar",
    iconPath: `${MAIN_ASSET_BASE_PATH}/nav-calendar.svg`,
  },
  {
    label: "마이",
    to: "/profile",
    iconPath: `${MAIN_ASSET_BASE_PATH}/nav-profile.svg`,
  },
];

export const BottomNavigation: React.FC = () => {
  const location = useLocation();
  const shouldHideNavigation = (hiddenRoutes as BottomNavigationHiddenRoute[]).some(
    (route: BottomNavigationHiddenRoute): boolean =>
      Boolean(matchPath({ path: route.path, end: true }, location.pathname)),
  );

  if (shouldHideNavigation) {
    return null;
  }

  return (
    <nav
      data-testid="bottom-navigation"
      aria-label="하단 내비게이션"
      className="fixed inset-x-0 bottom-0 z-50 flex h-[4.6875rem] w-full items-end justify-center gap-3 rounded-[99px] bg-white p-4 shadow-[0_0_16px_rgba(0,0,0,0.08)]"
    >
      {bottomNavigationItems.map(
        (item: BottomNavigationItem): React.ReactElement => (
          <NavLink
            key={item.to}
            to={item.to}
            className={({ isActive }: { isActive: boolean }): string =>
              `flex h-[2.6875rem] min-w-0 flex-1 flex-col items-center gap-1 px-1 text-center transition active:scale-95 ${
                isActive
                  ? "font-semibold text-[#364152]"
                  : "font-medium text-[#9AA4B2]"
              }`
            }
          >
            <span
              aria-hidden="true"
              className="h-6 w-6 shrink-0 bg-current"
              style={{
                WebkitMask: `url(${item.iconPath}) center / contain no-repeat`,
                mask: `url(${item.iconPath}) center / contain no-repeat`,
              }}
            />
            <span className="w-full truncate text-xs leading-[1.28] tracking-[-0.02em]">
              {item.label}
            </span>
          </NavLink>
        ),
      )}
    </nav>
  );
};
