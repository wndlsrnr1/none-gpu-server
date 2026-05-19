import React from "react";
import { ChevronLeft } from "lucide-react";

interface AuthHeaderProps {
  title?: string;
  description?: string;
  showBack?: boolean;
  onBack?: () => void;
  logo?: boolean;
  className?: string;
}

export function AuthHeader({
  title,
  description,
  showBack = false,
  onBack,
  logo = false,
  className = "",
}: AuthHeaderProps): React.ReactElement {
  return (
    <header className={`flex w-full flex-col items-start ${className}`}>
      {showBack && (
        <button
          type="button"
          onClick={(): void => {
            if (onBack) {
              onBack();
              return;
            }

            window.history.back();
          }}
          className="mb-[2rem] flex h-5 items-center gap-2 text-[1rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#121926]"
        >
          <ChevronLeft className="h-5 w-5" aria-hidden="true" />
          뒤로 가기
        </button>
      )}

      {logo && (
        <img
          src="/assets/auth/meeting-flow-logo.svg"
          alt="Meeting Flow"
          className="mx-auto h-[2.625rem] w-[14.56rem]"
        />
      )}

      {(title || description) && (
        <div className="flex w-full flex-col gap-2">
          {title && (
            <h1 className="text-[1.375rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#121926]">
              {title}
            </h1>
          )}
          {description && (
            <p className="whitespace-pre-line text-[0.9375rem] font-medium leading-[1.5] tracking-[-0.02em] text-[#697586]">
              {description}
            </p>
          )}
        </div>
      )}
    </header>
  );
}
