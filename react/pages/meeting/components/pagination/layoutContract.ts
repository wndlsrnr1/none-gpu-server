export const MEETING_LAYOUT_CONTRACT = {
  page: {
    widthMm: 210,
    heightMm: 297,
    gapMm: 8,
    margin: {
      leftMm: 22,
      rightMm: 22,
      topMm: 28,
      bottomMm: 28,
    },
  },
  pagination: {
    firstPageHeaderReservedMm: 66,
    lastPageFooterReservedMm: 26,
  },
  typography: {
    titlePx: 21,
    authorPx: 14,
  },
  logo: {
    widthMm: 35,
    heightMm: 12,
    allowedPositions: [
      "top-left",
      "top-center",
      "top-right",
      "bottom-left",
      "bottom-center",
      "bottom-right",
    ] as const,
  },
} as const;
