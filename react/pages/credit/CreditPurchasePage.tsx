
import React from 'react';
import { Check } from 'lucide-react';
import {
  AppPageContent,
  AppPageHeader,
  AppPageShell,
} from '../../components/Components';
import { PurchaseOptions } from './components/PurchaseOptions';
import { CREDIT_PACKAGES } from './constants';
import { usePurchase } from './hooks/usePurchase';

export const CreditPurchasePage: React.FC = () => {
  const { 
    selectedId, 
    isProcessing, 
    isSuccessModalOpen, 
    errorMessage,
    handleSelect, 
    handlePurchase, 
    closeSuccessModal,
    successMessage
  } = usePurchase();

  return (
    <AppPageShell background="bg-[#F8FAFC]" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="충전하기" />

      <AppPageContent as="main" className="flex flex-1 flex-col gap-[1.25rem] py-[1.5rem] pb-[8.25rem]">
        <section className="flex flex-col gap-[0.5rem] tracking-[-0.02em]">
          <h2 className="text-[1.375rem] font-semibold leading-[1.75rem] text-[#121926]">
            충전하기
          </h2>
          <p className="text-[0.9375rem] font-medium leading-[1.4375rem] text-[#697586]">
            필요한 만큼 충전하고 스마트하게 회의를 관리하세요.
          </p>
        </section>

        <PurchaseOptions 
          packages={CREDIT_PACKAGES} 
          selectedId={selectedId} 
          onSelect={handleSelect} 
        />

        {errorMessage && (
          <div className="rounded-[0.75rem] border border-red-100 bg-red-50 p-[1rem] text-center text-[0.875rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-red-600">
            {errorMessage}
          </div>
        )}
      </AppPageContent>

      <footer className="fixed inset-x-0 bottom-0 z-40 bg-[#F8FAFC]">
        <AppPageContent className="px-[1rem] pb-[0.75rem] pt-[0.5rem]">
          <div data-testid="credit-purchase-mobile-cta" className="w-full">
            <button
              type="button"
              onClick={handlePurchase}
              disabled={!selectedId || isProcessing}
              className={[
                'flex h-[3.4375rem] w-full items-center justify-center rounded-[0.5rem] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99] disabled:cursor-not-allowed',
                selectedId
                  ? 'bg-[#2B7FFF] text-white'
                  : 'bg-[#EEF2F6] text-[#CDD5DF]',
              ].join(' ')}
            >
              {isProcessing ? (
                <span className="flex items-center gap-[0.625rem]">
                  <span className="h-[1.125rem] w-[1.125rem] rounded-full border-2 border-white/30 border-t-white animate-spin" />
                  결제 진행 중...
                </span>
              ) : '결제 확정'}
            </button>
          </div>
        </AppPageContent>
      </footer>

      {isSuccessModalOpen && (
        <div className="fixed inset-0 z-[100] flex items-center justify-center bg-black/50 p-[1rem]">
          <section
            role="dialog"
            aria-modal="true"
            aria-labelledby="credit-purchase-success-title"
            aria-describedby="credit-purchase-success-description"
            className="w-full max-w-[20.5rem] overflow-hidden rounded-[1rem] bg-white shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]"
          >
            <div className="flex h-[9.375rem] flex-col items-center justify-center gap-[1rem] bg-white p-[1.25rem] tracking-[-0.02em]">
              <div className="flex h-[2.5rem] w-[2.5rem] items-center justify-center rounded-full bg-[#DCFAE6] text-[#17B26A]">
                <Check className="h-[1.25rem] w-[1.25rem]" strokeWidth={3} aria-hidden="true" />
              </div>
              <div className="flex w-full flex-col items-center gap-[0.5rem]">
                <h3
                  id="credit-purchase-success-title"
                  className="text-center text-[1.125rem] font-semibold leading-[1.4375rem] text-[#121926]"
                >
                  결제 성공
                </h3>
                <p
                  id="credit-purchase-success-description"
                  className="text-center text-[0.9375rem] font-normal leading-[1.4375rem] text-[#697586]"
                >
                  {successMessage || '충전이 완료되었습니다.'}
                </p>
              </div>
            </div>
            <div className="flex h-[5.1875rem] items-center bg-white px-[1rem] pb-[1rem] pt-[0.75rem]">
              <button
                type="button"
                onClick={closeSuccessModal}
                className="flex h-[3.4375rem] w-full items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
              >
                확인
              </button>
            </div>
          </section>
        </div>
      )}
    </AppPageShell>
  );
};
