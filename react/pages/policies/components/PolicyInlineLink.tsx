import React from "react";
import { Link, useLocation } from "react-router-dom";
import { getPolicyLabel, getPolicyPath } from "../policyCatalog";
import type { PolicyType } from "../types";

interface PolicyInlineLinkProps {
  policyType: PolicyType;
  className?: string;
  children: React.ReactNode;
}

export function PolicyInlineLink({
  policyType,
  className = "",
  children,
}: PolicyInlineLinkProps): React.JSX.Element {
  const location = useLocation();

  return (
    <Link
      to={getPolicyPath(policyType)}
      state={{ from: `${location.pathname}${location.search}` }}
      aria-label={`${getPolicyLabel(policyType)} 보기`}
      className={className}
    >
      {children}
    </Link>
  );
}
