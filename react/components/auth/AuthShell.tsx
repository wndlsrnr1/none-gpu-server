import React from "react";
import { authLayout } from "./authDesignTokens";

interface AuthShellProps {
  children: React.ReactNode;
  align?: "center" | "top";
  className?: string;
}

export function AuthShell({
  children,
  align = "top",
  className = "",
}: AuthShellProps): React.ReactElement {
  const alignment =
    align === "center" ? "flex items-center justify-center" : "flex justify-center";

  return (
    <main className={`${authLayout.shell} ${alignment} ${className}`}>
      <div className={authLayout.container}>{children}</div>
    </main>
  );
}
