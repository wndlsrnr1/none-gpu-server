import React from "react";

interface AuthDividerProps {
  label: string;
}

export function AuthDivider({ label }: AuthDividerProps): React.ReactElement {
  return (
    <div className="flex w-full items-center justify-center gap-2">
      <span className="h-px w-[5.5rem] bg-[#eef2f6]" />
      <span className="text-[0.8125rem] font-medium leading-[1.28] tracking-[-0.02em] text-[#9aa4b2]">
        {label}
      </span>
      <span className="h-px w-[5.5rem] bg-[#eef2f6]" />
    </div>
  );
}
