import React from 'react';
import { LogoPosition } from '../../types';
import { getLogoStyle } from '../../utils/logoStyle';
import { LOGO_SPEC, isRatioWithinTolerance } from '../../utils/logoSpec';

export interface LogoDisplayProps {
  /** The URL of the logo image to display */
  logoUrl?: string;
  /** The position of the logo relative to its container */
  logoPosition?: LogoPosition;
  /** Additional CSS classes to apply to the container or image */
  className?: string;
  /** The size of the logo: sm=h-8, md=h-10, lg=h-12 */
  size?: 'sm' | 'md' | 'lg';
  /** Render mode for backward compatibility */
  renderMode?: 'legacy' | 'spec-mm';
  /** Spec width in mm for logo rendering */
  specWidthMm?: number;
  /** Spec height in mm for logo rendering */
  specHeightMm?: number;
  /** Optional known source ratio (width / height) */
  sourceRatio?: number;
}

/**
 * A reusable component for displaying a user-uploaded logo or template logo.
 * Handles positioning via getLogoStyle and graceful error handling.
 */
export const LogoDisplay: React.FC<LogoDisplayProps> = ({
  logoUrl,
  logoPosition,
  className = '',
  size = 'md',
  renderMode = 'legacy',
  specWidthMm = LOGO_SPEC.targetMm.width,
  specHeightMm = LOGO_SPEC.targetMm.height,
  sourceRatio,
}) => {
  if (!logoUrl) {
    return null;
  }

  const sizeClasses = {
    sm: 'h-8',
    md: 'h-10',
    lg: 'h-12',
  };

  const heightClass = sizeClasses[size];
  const positionClass = logoPosition ? `absolute ${getLogoStyle(logoPosition)}` : '';

  const [detectedRatio, setDetectedRatio] = React.useState<number | null>(null);

  const handleError = (e: React.SyntheticEvent<HTMLImageElement, Event>) => {
    e.currentTarget.style.display = 'none';
  };

  const handleLoad = (e: React.SyntheticEvent<HTMLImageElement, Event>) => {
    const image = e.currentTarget;
    if (image.naturalWidth > 0 && image.naturalHeight > 0) {
      setDetectedRatio(image.naturalWidth / image.naturalHeight);
    }
  };

  const activeRatio = sourceRatio ?? detectedRatio ?? LOGO_SPEC.targetRatio;
  const shouldUseSpecHeight = isRatioWithinTolerance(activeRatio);
  const specStyle: React.CSSProperties = {
    width: shouldUseSpecHeight ? `${specWidthMm}mm` : 'auto',
    height: `${specHeightMm}mm`,
  };
  const imageClassName = renderMode === 'spec-mm'
    ? `object-contain opacity-90 ${className}`
    : `${heightClass} object-contain opacity-90 ${className}`;

  if (logoPosition) {
    return (
      <div className={`${positionClass} ${className}`}>
        <img
          src={logoUrl}
          alt="Logo"
          className={renderMode === 'spec-mm' ? 'object-contain opacity-90' : `${heightClass} object-contain opacity-90`}
          style={renderMode === 'spec-mm' ? specStyle : undefined}
          onError={handleError}
          onLoad={handleLoad}
        />
      </div>
    );
  }

  return (
    <img
      src={logoUrl}
      alt="Logo"
      className={imageClassName}
      style={renderMode === 'spec-mm' ? specStyle : undefined}
      onError={handleError}
      onLoad={handleLoad}
    />
  );
};
