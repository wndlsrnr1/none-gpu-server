import React from "react";
import { authLayout } from "./authDesignTokens";

export interface AuthTextFieldProps
  extends React.InputHTMLAttributes<HTMLInputElement> {
  icon?: React.ReactNode;
  trailing?: React.ReactNode;
  error?: string;
}

export const AuthTextField = React.forwardRef<HTMLInputElement, AuthTextFieldProps>(
  function AuthTextField(
    { icon, trailing, error, className = "", ...props },
    ref,
  ): React.ReactElement {
    return (
      <label className="flex w-full flex-col gap-[0.375rem]">
        <span
          className={`flex h-[2.75rem] w-full items-center gap-2 rounded-lg border border-[#e3e8ef] bg-white px-[0.875rem] py-3 ${authLayout.shadow}`}
        >
          {icon && <span className="shrink-0 text-[#9aa4b2]">{icon}</span>}
          <input
            ref={ref}
            className={`min-w-0 flex-1 bg-transparent text-[1rem] font-normal leading-[1.28] tracking-[-0.02em] text-[#121926] outline-none placeholder:text-[#9aa4b2] ${className}`}
            {...props}
          />
          {trailing && <span className="shrink-0 text-[#697586]">{trailing}</span>}
        </span>
        {error && (
          <span className="text-[0.75rem] font-normal leading-[1.28] tracking-[-0.02em] text-[#f04438]">
            {error}
          </span>
        )}
      </label>
    );
  },
);
