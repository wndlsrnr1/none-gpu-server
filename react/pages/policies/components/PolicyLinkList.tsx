import React from "react";
import { getPolicyLabel } from "../policyCatalog";
import type { PolicyType } from "../types";
import { PolicyInlineLink } from "./PolicyInlineLink";

interface PolicyLinkListProps {
  policyTypes: Array<PolicyType>;
  className?: string;
  linkClassName?: string;
}

export function PolicyLinkList({
  policyTypes,
  className = "",
  linkClassName = "",
}: PolicyLinkListProps): React.JSX.Element {
  return (
    <div className={className}>
      {policyTypes.map((policyType) => (
        <PolicyInlineLink
          key={policyType}
          policyType={policyType}
          className={linkClassName}
        >
          {getPolicyLabel(policyType)}
        </PolicyInlineLink>
      ))}
    </div>
  );
}
