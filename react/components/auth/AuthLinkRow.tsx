import React from "react";

interface AuthLinkItem {
  label: string;
  onClick: () => void;
}

interface AuthLinkRowProps {
  items: Array<AuthLinkItem>;
}

export function AuthLinkRow({ items }: AuthLinkRowProps): React.ReactElement {
  return (
    <nav className="flex items-center justify-center gap-3" aria-label="인증 링크">
      {items.map((item, index) => (
        <React.Fragment key={item.label}>
          {index > 0 && <span className="h-[0.9rem] w-px bg-[#cdd5df]" />}
          <button
            type="button"
            onClick={item.onClick}
            className="text-[0.875rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#4b5565]"
          >
            {item.label}
          </button>
        </React.Fragment>
      ))}
    </nav>
  );
}
