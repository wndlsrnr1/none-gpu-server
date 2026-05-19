import React from 'react';
import { useNavigate } from 'react-router';
import {
  AppPageContent,
  AppPageHeader,
  AppPageShell,
} from '../../components/Components';
import { useStorageLogic } from './hooks/useStorage';

const STORAGE_ASSET_BASE_PATH = '/assets/storage';

export const StoragePage: React.FC = () => {
  const navigate = useNavigate();
  const {
    usedGBString,
    percentage,
    items,
    isActive,
    planName,
    isLoading,
  } = useStorageLogic();

  return (
    <AppPageShell background="bg-[#F8FAFC]" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="데이터 사용량" />

      <AppPageContent as="main" className="flex flex-1 flex-col gap-[1.25rem] py-[1.5rem]">
        <section className="flex flex-col gap-[0.5rem]">
          <h2 className="text-[1.375rem] font-semibold leading-[1.75rem] tracking-[-0.02em] text-[#121926]">
            데이터 사용량
          </h2>
          <p className="text-[0.9375rem] font-medium leading-[1.4375rem] tracking-[-0.02em] text-[#697586]">
            현재 사용중인 데이터를 확인하고 관리합니다.
          </p>
        </section>

        <section className="flex w-full flex-col rounded-[0.75rem] bg-white shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]">
          <div className="flex flex-col gap-[0.75rem] px-[1.25rem] pt-[1rem]">
            <div className="flex flex-col gap-[0.3125rem]">
              <span className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#697586]">
                데이터 사용량
              </span>
              <strong className="text-[1.5rem] font-bold leading-[1.9375rem] tracking-[-0.02em] text-[#121926]">
                {isLoading ? '--' : usedGBString} GB
              </strong>
            </div>

            <div className="relative flex h-[6.375rem] w-full items-center justify-center">
              <img
                src={`${STORAGE_ASSET_BASE_PATH}/usage-gauge.svg`}
                alt=""
                aria-hidden="true"
                className="absolute bottom-[0.6875rem] left-1/2 h-[5.625rem] w-[10.625rem] -translate-x-1/2 object-contain"
              />
              <span className="absolute bottom-[1.25rem] left-1/2 -translate-x-1/2 text-[1.5rem] font-bold leading-[1.9375rem] tracking-[-0.02em] text-[#2B7FFF]">
                {isLoading ? '--' : percentage.toFixed(1)}%
              </span>
            </div>
          </div>

          <div className="flex flex-col gap-[0.75rem] px-[1.25rem] pb-[1rem] pt-[0.75rem]">
            <div className="flex h-[4.5625rem] w-full items-center rounded-[0.5rem] bg-[#F8FAFC] px-[0.5rem] py-[1rem]">
              <div className="flex min-w-0 flex-1 flex-col items-center gap-[0.5rem]">
                <span className="text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#4B5565]/80">
                  사용중인 요금제
                </span>
                <strong className="max-w-full truncate text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#121926]">
                  {isLoading ? '-' : planName}
                </strong>
              </div>

              <div className="mx-[0.875rem] h-[2.5625rem] w-px bg-[#EEF2F6]" aria-hidden="true" />

              <div className="flex min-w-0 flex-1 flex-col items-center gap-[0.5rem]">
                <span className="text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#4B5565]/80">
                  상태
                </span>
                <strong className="text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#121926]">
                  {isActive ? '활성화' : '비활성화'}
                </strong>
              </div>
            </div>

            <button
              type="button"
              onClick={() => navigate('/credit/purchase')}
              className="flex h-[2.75rem] w-full items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.125rem] py-[0.75rem] text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
            >
              저장공간 업그레이드
            </button>
          </div>
        </section>

        <section className="flex flex-col gap-[1rem] pt-[1.25rem]">
          <h3 className="text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#697586]">
            상세 사용량
          </h3>

          <div className="flex flex-col gap-[0.75rem]">
            {items.map((item) => (
              <button
                key={item.id}
                type="button"
                disabled={!item.link}
                onClick={() => item.link && navigate(item.link)}
                className="flex h-[4.8125rem] w-full items-start gap-[0.75rem] rounded-[0.75rem] bg-white px-[1rem] py-[1.125rem] text-left shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition enabled:active:scale-[0.99] disabled:cursor-default"
              >
                <span
                  className={`flex h-[1.75rem] w-[1.75rem] shrink-0 items-center justify-center rounded-[0.375rem] ${
                    item.icon === 'mic'
                      ? 'bg-[#EAF2FF]'
                      : item.icon === 'doc'
                        ? 'bg-[#FFFAEB]'
                        : 'bg-[#EEF2F6]'
                  }`}
                  aria-hidden="true"
                >
                  <img
                    src={`${STORAGE_ASSET_BASE_PATH}/${
                      item.icon === 'mic'
                        ? 'microphone.svg'
                        : item.icon === 'doc'
                          ? 'file-text.svg'
                          : 'database.svg'
                    }`}
                    alt=""
                    className="h-[1rem] w-[1rem]"
                  />
                </span>

                <span className="flex min-w-0 flex-1 flex-col justify-center gap-[0.375rem]">
                  <span className="flex min-w-0 items-center justify-between gap-[0.625rem]">
                    <span className="min-w-0 truncate text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
                      {item.label}
                    </span>
                    <span className="shrink-0 text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#2B7FFF]">
                      {item.sizeGB.toFixed(1)} GB
                    </span>
                  </span>
                  <span className="truncate text-[0.75rem] font-normal leading-[0.9375rem] tracking-[-0.02em] text-[#9AA4B2]">
                    {item.desc}
                  </span>
                </span>
              </button>
            ))}
          </div>
        </section>
      </AppPageContent>
    </AppPageShell>
  );
};
