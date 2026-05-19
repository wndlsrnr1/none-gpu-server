import React from "react";
import { ChevronRight } from "lucide-react";
import { AgreementItem, authLayout } from "./authDesignTokens";
import { CheckIcon } from "./AuthIcons";

interface AgreementCardProps {
  allChecked: boolean;
  items: Array<AgreementItem>;
  onAllChange: (checked: boolean) => void;
  onItemChange: (id: string, checked: boolean) => void;
}

interface AgreementCheckboxProps {
  checked: boolean;
}

function AgreementCheckbox({ checked }: AgreementCheckboxProps): React.ReactElement {
  return (
    <span
      aria-hidden="true"
      className={`pointer-events-none flex h-5 w-5 shrink-0 items-center justify-center rounded-[0.375rem] border ${
        checked
          ? "border-[#2b7fff] bg-[#2b7fff] text-white"
          : "border-[#e3e8ef] bg-white text-transparent"
      }`}
    >
      <CheckIcon className="h-[0.875rem] w-[0.875rem]" />
    </span>
  );
}

export function AgreementCard({
  allChecked,
  items,
  onAllChange,
  onItemChange,
}: AgreementCardProps): React.ReactElement {
  return (
    <section
      data-testid="auth-agreement-card"
      className={`w-full rounded-[0.75rem] bg-white p-4 ${authLayout.shadow}`}
    >
      <label className="relative flex h-10 cursor-pointer items-center gap-[0.6875rem]">
        <input
          type="checkbox"
          aria-label="전체 동의"
          checked={allChecked}
          onChange={(event) => onAllChange(event.target.checked)}
          className="absolute inset-0 z-10 h-full w-full cursor-pointer opacity-0"
        />
        <AgreementCheckbox checked={allChecked} />
        <span className="min-w-0 flex-1 text-[1rem] font-semibold leading-[1.5] tracking-[-0.02em] text-[#121926]">
          전체 동의
        </span>
      </label>

      <div className="my-[0.6875rem] h-px w-full bg-[#e3e8ef]" />

      <div className="flex flex-col gap-[0.6875rem]">
        {items.map((item) => (
          <div key={item.id} className="flex h-9 items-center gap-[0.6875rem]">
            <label className="relative flex min-w-0 flex-1 cursor-pointer items-center gap-[0.6875rem]">
              <input
                type="checkbox"
                aria-label={item.label}
                checked={item.checked}
                onChange={(event) => onItemChange(item.id, event.target.checked)}
                className="absolute inset-0 z-10 h-full w-full cursor-pointer opacity-0"
              />
              <AgreementCheckbox checked={item.checked} />
              <span className="min-w-0 flex-1 truncate text-[0.875rem] font-normal leading-[1.28] tracking-[-0.02em] text-[#121926]">
                {item.label}
              </span>
            </label>
            {item.detail ?? (
              <ChevronRight
                className="h-4 w-4 shrink-0 text-[#9aa4b2] opacity-50"
                aria-hidden="true"
              />
            )}
          </div>
        ))}
      </div>
    </section>
  );
}
