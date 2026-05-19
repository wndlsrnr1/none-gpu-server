import React from 'react';
import {
  A4_HEIGHT_MM,
  A4_PADDING_BOTTOM_MM,
  A4_PADDING_TOP_MM,
  A4_PADDING_X_MM,
  A4_WIDTH_MM,
} from './a4Layout';

interface A4PageFrameProps {
  children: React.ReactNode;
  className?: string;
  showTopBorder?: boolean;
  dataTestId?: string;
}

export const A4PageFrame: React.FC<A4PageFrameProps> = ({
  children,
  className = '',
  showTopBorder = true,
  dataTestId,
}) => {
  return (
    <div
      data-testid={dataTestId}
      className={`bg-white shadow-2xl relative overflow-hidden origin-top mx-auto ${className}`}
      style={{
        width: `${A4_WIDTH_MM}mm`,
        minHeight: `${A4_HEIGHT_MM}mm`,
      }}
    >
      {showTopBorder && (
        <div className="h-1.5 w-full bg-gradient-to-r from-gray-900 via-gray-700 to-gray-900 absolute top-0 left-0" />
      )}
      <div
        data-testid={dataTestId ? `${dataTestId}-content` : undefined}
        className="h-full flex flex-col"
        style={{
          paddingLeft: `${A4_PADDING_X_MM}mm`,
          paddingRight: `${A4_PADDING_X_MM}mm`,
          paddingTop: `${A4_PADDING_TOP_MM}mm`,
          paddingBottom: `${A4_PADDING_BOTTOM_MM}mm`,
        }}
      >
        {children}
      </div>
    </div>
  );
};
