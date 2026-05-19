
import React from 'react';
import { Check } from 'lucide-react';
import { CreditPackage } from '../types';

interface PurchaseOptionsProps {
  packages: CreditPackage[];
  selectedId: string | null;
  onSelect: (id: string) => void;
}

export const PurchaseOptions: React.FC<PurchaseOptionsProps> = ({ packages, selectedId, onSelect }) => {
  return (
    <div className="flex w-full flex-col gap-[0.6875rem]">
      {packages.map((pkg): React.ReactElement => {
        const isSelected = selectedId === pkg.id;

        return (
          <button
            key={pkg.id}
            type="button"
            data-testid={`credit-package-${pkg.id}`}
            disabled={!pkg.isPurchasable}
            aria-pressed={isSelected}
            onClick={(): void => onSelect(pkg.id)}
            className={[
              'relative flex h-[5.125rem] w-full flex-col items-start justify-center rounded-[0.75rem] bg-white px-[1rem] py-[1.125rem] text-left tracking-[-0.02em] transition active:scale-[0.99]',
              isSelected
                ? 'border-2 border-[#2B7FFF] shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]'
                : 'border border-[#EEF2F6]',
              !pkg.isPurchasable && 'cursor-not-allowed opacity-60',
            ].filter(Boolean).join(' ')}
          >
            <span className="text-[1rem] font-semibold leading-[1.25rem] text-[#121926]">
              {pkg.label}
            </span>
            <span className="mt-[0.375rem] flex w-full min-w-0 items-center justify-between gap-[0.375rem]">
              <span className="min-w-0 text-[0.8125rem] font-normal leading-[1.0625rem] text-[#697586]">
                {pkg.desc}
              </span>
              <strong className="shrink-0 text-[1rem] font-bold leading-[1.25rem] text-[#2B7FFF]">
                {pkg.priceLabel}
              </strong>
            </span>

            {isSelected && (
              <span className="absolute right-[0.5rem] top-[0.5rem] flex h-[1.25rem] w-[1.25rem] items-center justify-center rounded-[0.375rem] bg-[#2B7FFF] text-white">
                <Check className="h-[0.875rem] w-[0.875rem]" strokeWidth={3} aria-hidden="true" />
              </span>
            )}
          </button>
        );
      })}
    </div>
  );
};
