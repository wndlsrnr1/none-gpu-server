import { useState, useCallback } from 'react';

const A4_WIDTH = 794;
const PADDING = 32;
export const MIN_ZOOM = 0.3;
export const MAX_ZOOM = 1.5;
export const STEP = 0.1;

export function useDocumentZoom() {
  const calculateInitialZoom = useCallback((containerWidth?: number) => {
    if (typeof window === 'undefined') return 1.0;

    const targetWidth = containerWidth ?? window.innerWidth;
    const isMobile = window.innerWidth < 768;

    let calculatedZoom: number;

    if (isMobile) {
      calculatedZoom = (targetWidth - PADDING) / A4_WIDTH;
    } else {
      if (containerWidth) {
        calculatedZoom = (containerWidth - PADDING) / A4_WIDTH;
      } else if (targetWidth < A4_WIDTH + PADDING) {
        calculatedZoom = (targetWidth - PADDING) / A4_WIDTH;
      } else {
        calculatedZoom = 1.0;
      }
    }

    return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, calculatedZoom));
  }, []);

  const [zoomLevel, setZoomLevel] = useState<number>(calculateInitialZoom);

  const handleZoomIn = useCallback(() => {
    setZoomLevel((prev) => Math.min(prev + STEP, MAX_ZOOM));
  }, []);

  const handleZoomOut = useCallback(() => {
    setZoomLevel((prev) => Math.max(prev - STEP, MIN_ZOOM));
  }, []);

  const handleReset = useCallback((containerWidth?: number) => {
    setZoomLevel(calculateInitialZoom(containerWidth));
  }, [calculateInitialZoom]);

  const fitToWidth = useCallback((availableWidthPx: number): void => {
    if (availableWidthPx <= 0) {
      return;
    }

    const fittedZoom = availableWidthPx / A4_WIDTH;
    setZoomLevel(Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, fittedZoom)));
  }, []);

  return {
    zoomLevel,
    handleZoomIn,
    handleZoomOut,
    handleReset,
    calculateInitialZoom,
    fitToWidth
  };
}
