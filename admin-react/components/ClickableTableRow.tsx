import { KeyboardEvent, MouseEvent, ReactNode } from "react";

interface ClickableTableRowProps {
  children: ReactNode;
  className?: string;
  onActivate: () => void;
}

const INTERACTIVE_ROW_TARGET_SELECTOR = "a, button, input, select, textarea, label, .action-cell";

function isInteractiveRowTarget(target: EventTarget | null): boolean {
  if (!(target instanceof Element)) {
    return false;
  }

  return target.closest(INTERACTIVE_ROW_TARGET_SELECTOR) !== null;
}

export function ClickableTableRow({
  children,
  className,
  onActivate
}: ClickableTableRowProps): JSX.Element {
  const handleClick = (event: MouseEvent<HTMLTableRowElement>): void => {
    if (isInteractiveRowTarget(event.target)) {
      return;
    }

    onActivate();
  };

  const handleKeyDown = (event: KeyboardEvent<HTMLTableRowElement>): void => {
    if (event.key !== "Enter" && event.key !== " ") {
      return;
    }

    event.preventDefault();
    onActivate();
  };

  const combinedClassName = ["clickable-row", className].filter(Boolean).join(" ");

  return (
    <tr className={combinedClassName} tabIndex={0} onClick={handleClick} onKeyDown={handleKeyDown}>
      {children}
    </tr>
  );
}
