import React from "react";
import { AuthPrimaryButtonProps, authLayout } from "./authDesignTokens";

export function AuthPrimaryButton({
  children,
  className = "",
  tone = "primary",
  disabled,
  ...props
}: AuthPrimaryButtonProps): React.ReactElement {
  const disabledTone =
    disabled || tone === "disabled"
      ? "bg-[#eef2f6] text-[#cdd5df]"
      : "bg-[#2b7fff] text-white active:scale-[0.99]";

  return (
    <button
      className={`flex h-[3.4375rem] w-full items-center justify-center gap-[0.625rem] rounded-lg px-[1.375rem] py-4 text-center text-[1.125rem] font-semibold leading-[1.28] tracking-[-0.02em] transition ${authLayout.shadow} disabled:cursor-not-allowed ${disabledTone} ${className}`}
      disabled={disabled}
      {...props}
    >
      {children}
    </button>
  );
}
