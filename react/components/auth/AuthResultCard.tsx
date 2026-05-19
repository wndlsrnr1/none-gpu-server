import React from "react";
import { CheckCircle2 } from "lucide-react";
import { authLayout } from "./authDesignTokens";

interface AuthResultCardProps {
  value?: string;
  title?: string;
  description?: string;
  children?: React.ReactNode;
}

export function AuthResultCard({
  value,
  title,
  description,
  children,
}: AuthResultCardProps): React.ReactElement {
  return (
    <section
      data-testid="auth-result-card"
      className={`flex w-full flex-col items-center justify-center rounded-xl bg-white px-4 py-7 text-center ${authLayout.shadow}`}
    >
      {!value && (
        <CheckCircle2 className="mb-4 h-10 w-10 text-[#2b7fff]" aria-hidden="true" />
      )}
      {title && (
        <h2 className="text-[1.375rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#121926]">
          {title}
        </h2>
      )}
      {value && (
        <p className="text-[1rem] font-semibold leading-[1.5] tracking-[-0.02em] text-[#121926]">
          {value}
        </p>
      )}
      {description && (
        <p className="mt-2 whitespace-pre-line text-[0.9375rem] font-medium leading-[1.5] tracking-[-0.02em] text-[#697586]">
          {description}
        </p>
      )}
      {children}
    </section>
  );
}
