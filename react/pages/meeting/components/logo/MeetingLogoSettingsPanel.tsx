import React, { useRef } from 'react';
import { Upload } from 'lucide-react';
import { LogoPosition } from '@/types';
import { LogoAnalysis, LOGO_SPEC, getLogoRatioMessage, getSavedLogoRatioMessage } from '@/utils/logoSpec';

interface MeetingLogoSettingsPanelProps {
  logoPreview?: string;
  logoPosition?: LogoPosition;
  logoAnalysis?: LogoAnalysis | null;
  onLogoUpload?: (file: File) => void;
  onLogoPositionChange?: (position: LogoPosition) => void;
}

const positionMap: { id: LogoPosition; label: string }[] = [
  { id: 'top-left', label: '상단 좌' },
  { id: 'top-center', label: '상단 중' },
  { id: 'top-right', label: '상단 우' },
  { id: 'bottom-left', label: '하단 좌' },
  { id: 'bottom-center', label: '하단 중' },
  { id: 'bottom-right', label: '하단 우' },
];

export const MeetingLogoSettingsPanel: React.FC<MeetingLogoSettingsPanelProps> = ({
  logoPreview,
  logoPosition,
  logoAnalysis,
  onLogoUpload,
  onLogoPositionChange,
}) => {
  const fileInputRef = useRef<HTMLInputElement>(null);

  if (!onLogoUpload || !onLogoPositionChange) {
    return null;
  }

  return (
    <div
      data-testid="meeting-logo-settings-panel"
      className="flex shrink-0 flex-col gap-[1.5rem] rounded-[0.75rem] border border-[#EEF2F6] bg-white px-[1.25rem] py-[1.5rem] tracking-[-0.02em]"
    >
      <h3 className="text-[1.25rem] font-semibold leading-[1.625rem] text-[#121926]">로고 설정</h3>

      <div className="flex flex-col gap-[0.5rem]">
        <label className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">
          로고 업로드
        </label>
        <button
          type="button"
          data-testid="meeting-logo-upload-box"
          className="group relative flex h-[6.875rem] w-full items-center justify-center overflow-hidden rounded-[0.5rem] border border-dashed border-[#CDD5DF] bg-[#FCFCFD] transition hover:bg-[#F8FAFC]"
          onClick={() => fileInputRef.current?.click()}
        >
          {logoPreview ? (
            <>
              <img src={logoPreview} className="h-full w-full object-contain p-[0.75rem]" alt="로고 미리보기" />
              <span className="absolute inset-0 flex items-center justify-center bg-black/35 text-[0.875rem] font-semibold leading-[1.125rem] text-white opacity-0 transition group-hover:opacity-100">
                변경하기
              </span>
            </>
          ) : (
            <span className="inline-flex h-[2.125rem] items-center justify-center gap-[0.25rem] rounded-[0.5rem] bg-[#2B7FFF] px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
              <Upload className="h-[1rem] w-[1rem]" aria-hidden="true" />
              파일 선택
            </span>
          )}
          <input
            type="file"
            ref={fileInputRef}
            className="hidden"
            accept="image/*"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (file) {
                onLogoUpload(file);
              }
            }}
          />
        </button>

        {!logoAnalysis ? (
          <p className="w-full max-w-[16rem] text-[0.75rem] font-normal leading-[0.9375rem] text-[#697586]">
            권장 로고 규격: 35 x 12mm (파일 크기 최대 10mb)
            <br />
            저장시 세로 12mm 기준으로 비율 유지 저장됩니다.
            <br />
            1:1 이미지는 142 x 142px로 저장
          </p>
        ) : (
          <p className="w-full max-w-[16rem] text-[0.75rem] font-normal leading-[0.9375rem] text-[#697586]">
            {getLogoRatioMessage(logoAnalysis)}
            {!logoAnalysis.isWithinTolerance && ` 세로 ${LOGO_SPEC.targetMm.height}mm 기준으로 저장됩니다.`}
            <br />
            {getSavedLogoRatioMessage(logoAnalysis)}
          </p>
        )}
      </div>

      <div className="flex flex-col gap-[0.5rem]">
        <span className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">로고 배치</span>
        <div className="grid grid-cols-3 gap-[0.5rem]">
          {positionMap.map((pos) => {
            const isSelected = logoPosition === pos.id;
            return (
              <button
                key={pos.id}
                type="button"
                aria-label={`로고 배치 ${pos.label}`}
                data-testid={`meeting-logo-position-${pos.id}`}
                onClick={() => onLogoPositionChange(pos.id)}
                className={`flex h-[3.25rem] min-w-[3.375rem] items-center justify-center gap-[0.125rem] rounded-[0.5rem] border px-[0.75rem] py-[0.5rem] text-center text-[1rem] font-medium leading-[1.25rem] transition ${
                  isSelected
                    ? 'border-[#2B7FFF] bg-[#EAF2FF] text-[#2B7FFF]'
                    : 'border-[#E3E8EF] bg-white text-[#4B5565] hover:bg-[#F8FAFC]'
                }`}
              >
                {isSelected && (
                  <img
                    src="/assets/templates/check-blue.svg"
                    alt=""
                    aria-hidden="true"
                    data-testid={`meeting-logo-position-check-${pos.id}`}
                    className="h-[0.875rem] w-[0.875rem]"
                  />
                )}
                {pos.label}
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};
