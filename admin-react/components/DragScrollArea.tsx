import { MouseEvent, PointerEvent, ReactNode, useRef, useState } from "react";

interface DragScrollAreaProps {
  children: ReactNode;
  className?: string;
}

interface DragScrollState {
  pointerId: number;
  startX: number;
  scrollLeft: number;
  moved: boolean;
}

const INTERACTIVE_SELECTOR = "a, button, input, select, textarea, label, [role='button']";
const DRAG_THRESHOLD_PX = 3;

function isInteractiveTarget(target: EventTarget | null): boolean {
  if (!(target instanceof Element)) {
    return false;
  }

  return target.closest(INTERACTIVE_SELECTOR) !== null;
}

export function DragScrollArea({ children, className }: DragScrollAreaProps): JSX.Element {
  const scrollAreaRef = useRef<HTMLDivElement | null>(null);
  const dragStateRef = useRef<DragScrollState | null>(null);
  const suppressClickRef = useRef(false);
  const [isDragging, setIsDragging] = useState(false);

  const finishDrag = (event: PointerEvent<HTMLDivElement>): void => {
    const currentDragState = dragStateRef.current;
    const scrollArea = scrollAreaRef.current;

    if (!currentDragState || currentDragState.pointerId !== event.pointerId) {
      return;
    }

    if (scrollArea?.hasPointerCapture(event.pointerId)) {
      scrollArea.releasePointerCapture(event.pointerId);
    }

    suppressClickRef.current = currentDragState.moved;
    dragStateRef.current = null;
    setIsDragging(false);
  };

  const handlePointerDown = (event: PointerEvent<HTMLDivElement>): void => {
    const scrollArea = scrollAreaRef.current;

    if (event.button !== 0 || !scrollArea || isInteractiveTarget(event.target)) {
      return;
    }

    if (scrollArea.scrollWidth <= scrollArea.clientWidth) {
      return;
    }

    dragStateRef.current = {
      pointerId: event.pointerId,
      startX: event.clientX,
      scrollLeft: scrollArea.scrollLeft,
      moved: false
    };
  };

  const handlePointerMove = (event: PointerEvent<HTMLDivElement>): void => {
    const currentDragState = dragStateRef.current;
    const scrollArea = scrollAreaRef.current;

    if (!currentDragState || !scrollArea || currentDragState.pointerId !== event.pointerId) {
      return;
    }

    const dragDistance = event.clientX - currentDragState.startX;

    if (Math.abs(dragDistance) <= DRAG_THRESHOLD_PX) {
      return;
    }

    if (!currentDragState.moved) {
      currentDragState.moved = true;
      scrollArea.setPointerCapture(event.pointerId);
      setIsDragging(true);
    }

    scrollArea.scrollLeft = currentDragState.scrollLeft - dragDistance;
    event.preventDefault();
  };

  const handleClickCapture = (event: MouseEvent<HTMLDivElement>): void => {
    if (!suppressClickRef.current) {
      return;
    }

    suppressClickRef.current = false;
    event.preventDefault();
    event.stopPropagation();
  };

  const combinedClassName = [
    className,
    "drag-scroll-area",
    isDragging ? "drag-scroll-area-active" : null
  ].filter(Boolean).join(" ");

  return (
    <div
      ref={scrollAreaRef}
      className={combinedClassName}
      onClickCapture={handleClickCapture}
      onPointerCancel={finishDrag}
      onPointerDown={handlePointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={finishDrag}
    >
      {children}
    </div>
  );
}
