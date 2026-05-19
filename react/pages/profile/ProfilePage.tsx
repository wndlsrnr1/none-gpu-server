import React from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { AppPageContent, AppPageHeader, AppPageShell } from '../../components/Components';
import { useAuth } from '../../auth/AuthProvider';
import { authService } from '../../services/authService';
import dashboard from '../../api/modules/dashboard';
import wallet from '../../api/modules/wallet';
import {
  PROFILE_MODAL_PRIMARY_BUTTON_CLASS,
  PROFILE_MODAL_SECONDARY_BUTTON_CLASS,
} from './components/modals/ProfileModalFrame';

interface ProfileMenuItem {
  label: string;
  to: string;
  iconPath: string;
}

const PROFILE_ASSET_BASE_PATH = '/assets/profile';

const profileMenuItems: ProfileMenuItem[] = [
  {
    label: '데이터 사용량',
    to: '/storage',
    iconPath: `${PROFILE_ASSET_BASE_PATH}/floppy-disk.svg`,
  },
  {
    label: '이용 확인 및 충전',
    to: '/credit',
    iconPath: `${PROFILE_ASSET_BASE_PATH}/credit-card.svg`,
  },
  {
    label: '회의 양식 만들기',
    to: '/templates/new',
    iconPath: `${PROFILE_ASSET_BASE_PATH}/file-plus.svg`,
  },
  {
    label: '공지 사항',
    to: '/notice',
    iconPath: `${PROFILE_ASSET_BASE_PATH}/megaphone-simple.svg`,
  },
  {
    label: '1:1 문의',
    to: '/support',
    iconPath: `${PROFILE_ASSET_BASE_PATH}/seal-question.svg`,
  },
  {
    label: '회의 에러 복구',
    to: '/meeting/recovery',
    iconPath: `${PROFILE_ASSET_BASE_PATH}/arrows-counter-clockwise.svg`,
  },
];

export const ProfilePage: React.FC = () => {
  const { user } = useAuth();
  const [isLogoutConfirmOpen, setIsLogoutConfirmOpen] = React.useState(false);
  const { data: walletData } = useQuery(wallet.getWallet());
  const { data: myStats } = useQuery(dashboard.getMyStats());

  const creditBalance = Math.max(0, walletData?.creditBalance ?? user?.totalMinutes ?? user?.credit ?? 0);
  const remainingHours = Math.floor(creditBalance / 60);
  const remainingMinutes = creditBalance % 60;
  const usedStorageGB = ((myStats?.totalAudioStorageBytes ?? 0) / (1024 ** 3)).toFixed(2);

  return (
    <AppPageShell background="bg-[#F8FAFC]" className="flex min-h-screen flex-col pb-[5.75rem] font-sans text-[#121926]">
      <AppPageHeader title="마이페이지" />

      <AppPageContent
        as="main"
        data-testid="profile-page-content"
        className="flex flex-1 flex-col items-center gap-[1.25rem] py-[1.5rem] pb-[2rem]"
      >
        <section className="flex w-full flex-col overflow-hidden rounded-[0.75rem] bg-white shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]">
          <div className="flex min-h-[5.5625rem] items-center gap-[0.6875rem] border-b border-[#EEF2F6] px-[1.25rem] pb-[1rem] pt-[1.25rem]">
            <div className="min-w-0 flex-1">
              <h2 className="truncate text-[1.375rem] font-semibold leading-[1.75rem] tracking-[-0.02em] text-[#121926]">
                {user?.name || '사용자'}
              </h2>
              <p className="mt-[0.4375rem] truncate text-[0.875rem] font-normal leading-[1.125rem] tracking-[-0.02em] text-[#697586]/70">
                {user?.email || '이메일 없음'}
              </p>
            </div>
            <Link
              to="/profile/info"
              className="flex h-[2.125rem] shrink-0 items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.75rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-95"
            >
              내 정보 관리
            </Link>
          </div>

          <div className="flex flex-col gap-[0.75rem] px-[1.25rem] pb-[1rem] pt-[0.75rem]">
            <div className="overflow-hidden rounded-[0.5rem] border border-[#EEF2F6]">
              <div className="flex h-[1.9375rem] items-center justify-center bg-[rgba(86,97,255,0.1)] px-[0.9375rem] text-center text-[0.75rem] font-bold leading-[0.9375rem] tracking-[-0.02em] text-[#5661FF]">
                스타터 패키지 (기본 무료 이용)
              </div>
              <div className="flex h-[4.875rem] items-center px-[0.5rem]">
                <div className="flex min-w-0 flex-1 flex-col items-center gap-[0.5rem]">
                  <span className="text-center text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#4B5565]/80">
                    남은 이용시간
                  </span>
                  <strong className="text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]">
                    {remainingHours}시간 {remainingMinutes}분
                  </strong>
                </div>
                <div className="h-[2.875rem] w-px shrink-0 bg-[#EEF2F6]" />
                <div className="flex min-w-0 flex-1 flex-col items-center gap-[0.5rem]">
                  <span className="text-center text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#4B5565]/80">
                    데이터 사용량
                  </span>
                  <strong className="text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]">
                    {usedStorageGB}GB
                  </strong>
                </div>
              </div>
            </div>

            <Link
              to="/credit/purchase"
              className="flex h-[2.75rem] items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.125rem] text-center text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
            >
              충전하기
            </Link>
          </div>
        </section>

        <nav aria-label="마이페이지 메뉴" className="flex w-full flex-col gap-[0.625rem]">
          {profileMenuItems.map(
            (item: ProfileMenuItem): React.ReactElement => (
              <Link
                key={item.to}
                to={item.to}
                className="flex h-[3.375rem] items-center gap-[0.5rem] rounded-[0.75rem] bg-white px-[1rem] pb-[0.875rem] pt-[1rem] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
              >
                <img src={item.iconPath} alt="" className="h-[1.25rem] w-[1.25rem] shrink-0" aria-hidden="true" />
                <span className="min-w-0 flex-1 truncate text-[1rem] font-medium leading-[1.5rem] tracking-[-0.02em] text-[#121926]">
                  {item.label}
                </span>
                <img
                  src={`${PROFILE_ASSET_BASE_PATH}/chevron-right.svg`}
                  alt=""
                  className="h-[1rem] w-[1rem] shrink-0"
                  aria-hidden="true"
                />
              </Link>
            ),
          )}
        </nav>

        <button
          type="button"
          onClick={(): void => setIsLogoutConfirmOpen(true)}
          className="flex h-[2.75rem] w-full items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[1.125rem] text-center text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#F04438] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
        >
          로그아웃
        </button>
      </AppPageContent>

      {isLogoutConfirmOpen && (
        <div className="fixed inset-0 z-[100] flex items-center justify-center bg-black/50 p-[1rem]">
          <section
            role="dialog"
            aria-modal="true"
            aria-labelledby="profile-logout-confirm-title"
            aria-describedby="profile-logout-confirm-description"
            className="w-full max-w-[20.5rem] overflow-hidden rounded-[1rem] bg-white shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]"
          >
            <div className="flex w-full flex-col items-center justify-center gap-[1rem] bg-white px-[1.25rem] pb-[1.25rem] pt-[2rem] text-center">
              <div className="flex w-full flex-col items-start gap-[0.5rem]">
                <h2
                  id="profile-logout-confirm-title"
                  className="w-full text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]"
                >
                  로그아웃
                </h2>
                <p
                  id="profile-logout-confirm-description"
                  className="w-full text-center text-[0.9375rem] font-normal leading-[1.40625rem] tracking-[-0.02em] text-[#697586]"
                >
                  로그아웃 하시겠습니까?
                </p>
              </div>
            </div>

            <footer className="flex h-[5.1875rem] w-full items-center gap-[0.75rem] bg-white px-[1rem] pb-[1rem] pt-[0.75rem]">
              <button
                type="button"
                onClick={(): void => setIsLogoutConfirmOpen(false)}
                className={PROFILE_MODAL_SECONDARY_BUTTON_CLASS}
              >
                취소
              </button>
              <button
                type="button"
                onClick={(): void => {
                  void authService.logout();
                }}
                className={PROFILE_MODAL_PRIMARY_BUTTON_CLASS}
              >
                로그아웃
              </button>
            </footer>
          </section>
        </div>
      )}
    </AppPageShell>
  );
};
