import React, { useState, useEffect, useRef } from "react";
import { useNavigate } from "react-router";
import { authService } from "../../services/authService";

const NavIcons = {
  Records: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={1.5}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M8.25 6.75h12M8.25 12h12m-12 5.25h12M3.75 6.75h.008v.008H3.75V6.75zm0 5.25h.008v.008H3.75V12zm0 5.25h.008v.008H3.75v-.008z"
      />
    </svg>
  ),
  Calendar: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={1.5}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M6.75 3v2.25M17.25 3v2.25M3 18.75V7.5a2.25 2.25 0 012.25-2.25h13.5A2.25 2.25 0 0121 7.5v11.25m-18 0A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75m-18 0v-7.5A2.25 2.25 0 015.25 9h13.5A2.25 2.25 0 0121 11.25v7.5m-9-6h.008v.008H12v-.008zM12 15h.008v.008H12V15zm0 2.25h.008v.008H12v-.008zM9.75 15h.008v.008H9.75V15zm0 2.25h.008v.008H9.75v-.008zM7.5 15h.008v.008H9.75V15zm0 2.25h.008v.008H7.5v-.008zM14.25 15h.008v.008H14.25V15zm0 2.25h.008v.008H14.25v-.008zM16.5 15h.008v.008H16.5V15zm0 2.25h.008v.008H16.5v-.008z"
      />
    </svg>
  ),
  Box: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={1.5}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M21 7.5l-9-5.25L3 7.5m18 0l-9 5.25m9-5.25v9l-9 5.25M3 7.5l9 5.25M3 7.5v9l9 5.25m0-9v9"
      />
    </svg>
  ),
  Credit: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={1.5}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M2.25 8.25h19.5M2.25 9h19.5m-16.5 5.25h6m-6 2.25h3m-3.75 3h15a2.25 2.25 0 002.25-2.25V6.75A2.25 2.25 0 0019.5 4.5h-15a2.25 2.25 0 00-2.25 2.25v10.5A2.25 2.25 0 004.5 19.5z"
      />
    </svg>
  ),
  Notice: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={1.5}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M10.34 3.94A9 9 0 0 1 18 12v3.75l1.5 1.5H4.5L6 15.75V12a9 9 0 0 1 4.34-8.06Z"
      />
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M9.75 18.75a2.25 2.25 0 0 0 4.5 0"
      />
    </svg>
  ),
  Template: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={1.5}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M12 7.5h1.5m-1.5 3h1.5m-7.5 3h7.5m-7.5 3h7.5m3-9h3.375c.621 0 1.125.504 1.125 1.125V18a2.25 2.25 0 01-2.25 2.25M16.5 7.5V18a2.25 2.25 0 002.25 2.25M16.5 7.5V4.875c0-.621-.504-1.125-1.125-1.125H4.125C3.504 3.75 3 4.254 3 4.875V18a2.25 2.25 0 002.25 2.25h13.5M6 7.5h3v3H6v-3z"
      />
    </svg>
  ),
  Logout: (
    <svg
      className="w-6 h-6"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path>
      <polyline points="16 17 21 12 16 7"></polyline>
      <line x1="21" x2="9" y1="12" y2="12"></line>
    </svg>
  ),
  Mic: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={1.5}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M12 18.75a6 6 0 006-6v-1.5m-6 7.5a6 6 0 01-6-6v-1.5m6 7.5v3.75m-3.75 0h7.5M12 15.75a3 3 0 01-3-3V4.5a3 3 0 116 0v8.25a3 3 0 01-3 3z"
      />
    </svg>
  ),
  Upload: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={1.5}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M3 16.5v2.25A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75V16.5m-13.5-9L12 3m0 0l4.5 4.5M12 3v13.5"
      />
    </svg>
  ),
  Recovery: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={1.5}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M16.023 9.348h4.992v-.001M2.985 19.644v-4.992m0 0h4.992m-4.992 0l3.181 3.183a8.25 8.25 0 0013.803-3.7M4.031 9.865A8.25 8.25 0 0117.834 6.165l3.181 3.183"
      />
    </svg>
  ),
  Plus: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={2}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M12 4.5v15m7.5-7.5h-15"
      />
    </svg>
  ),
  Menu: (
    <svg
      className="w-6 h-6"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={1.5}
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M3.75 6.75h16.5M3.75 12h16.5m-16.5 5.25h16.5"
      />
    </svg>
  ),
};

export const FloatingNavigation: React.FC<{
  onFileSelected: (file: File) => void;
}> = ({ onFileSelected }) => {
  const navigate = useNavigate();
  const [isPlusFabOpen, setIsPlusFabOpen] = useState(false);
  const [isMenuFabOpen, setIsMenuFabOpen] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    const closeMenus = () => {
      if (isPlusFabOpen) setIsPlusFabOpen(false);
      if (isMenuFabOpen) setIsMenuFabOpen(false);
    };
    window.addEventListener("click", closeMenus);
    return () => window.removeEventListener("click", closeMenus);
  }, [isPlusFabOpen, isMenuFabOpen]);

  const handleLogout = () => {
    if (window.confirm("로그아웃 하시겠습니까?")) {
      void authService.logout();
    }
  };

  return (
    <>
      <input
        type="file"
        ref={fileInputRef}
        className="hidden"
        accept="audio/*,video/*"
        onChange={(e) => {
          const file = e.target.files?.[0];
          if (file) onFileSelected(file);
        }}
      />

      <div className="fixed bottom-6 right-4 md:bottom-10 md:right-6 flex flex-col md:flex-row items-end md:items-end gap-3 md:gap-4 z-50">
        {/* Menu FAB (Grey) */}
        <div className="relative">
          {isMenuFabOpen && (
            <div className="absolute bottom-16 right-0 mb-3 w-56 bg-white/95 backdrop-blur-xl rounded-[18px] shadow-2xl border border-gray-100/50 overflow-hidden flex flex-col animate-enter origin-bottom-right py-2">
              <button
                onClick={() => navigate("/records")}
                className="px-5 py-3.5 text-left hover:bg-gray-100 text-[15px] text-gray-900 flex items-center gap-4 font-medium transition-colors"
              >
                {NavIcons.Records} 모든 회의 기록
              </button>
              <button
                onClick={() => navigate("/calendar")}
                className="px-5 py-3.5 text-left hover:bg-gray-100 text-[15px] text-gray-900 flex items-center gap-4 font-medium transition-colors"
              >
                {NavIcons.Calendar} 캘린더
              </button>
              <button
                onClick={() => navigate("/storage")}
                className="px-5 py-3.5 text-left hover:bg-gray-100 text-[15px] text-gray-900 flex items-center gap-4 font-medium transition-colors"
              >
                {NavIcons.Box} 데이터 보관
              </button>
              <button
                onClick={() => navigate("/credit")}
                className="px-5 py-3.5 text-left hover:bg-gray-100 text-[15px] text-gray-900 flex items-center gap-4 font-medium transition-colors"
              >
                {NavIcons.Credit} 크레딧
              </button>
              <button
                onClick={() => navigate("/templates")}
                className="px-5 py-3.5 text-left hover:bg-gray-100 text-[15px] text-gray-900 flex items-center gap-4 font-medium transition-colors"
              >
                {NavIcons.Template} 회의양식 만들기
              </button>
              <button
                onClick={() => navigate("/notice")}
                className="px-5 py-3.5 text-left hover:bg-gray-100 text-[15px] text-gray-900 flex items-center gap-4 font-medium transition-colors"
              >
                {NavIcons.Notice} 공지사항
              </button>
              <button
                onClick={() => navigate("/meeting/recovery")}
                className="px-5 py-3.5 text-left hover:bg-gray-100 text-[15px] text-gray-900 flex items-center gap-4 font-medium transition-colors"
              >
                {NavIcons.Recovery} 회의 에러 복구
              </button>

              <div className="h-px bg-gray-100 mx-4 my-1"></div>
              <button
                onClick={handleLogout}
                className="px-5 py-3.5 text-left hover:bg-red-50 text-[15px] text-red-500 flex items-center gap-4 font-medium transition-colors"
              >
                {NavIcons.Logout} 로그아웃
              </button>
            </div>
          )}
          <button
            onClick={(e) => {
              e.stopPropagation();
              setIsMenuFabOpen(!isMenuFabOpen);
              setIsPlusFabOpen(false);
            }}
            className={`w-12 h-12 rounded-full shadow-md flex items-center justify-center transition-all duration-200 border border-gray-200 hover-3d ${isMenuFabOpen ? "bg-gray-100 text-gray-900" : "bg-white text-gray-600 hover:bg-gray-50"}`}
          >
            {NavIcons.Menu}
          </button>
        </div>

        {/* Plus FAB (Blue) */}
        <div className="relative">
          {isPlusFabOpen && (
            <div className="absolute bottom-16 right-0 mb-3 w-48 bg-white/95 backdrop-blur-xl rounded-[18px] shadow-2xl border border-gray-100/50 overflow-hidden flex flex-col animate-enter origin-bottom-right py-2">
              <button
                onClick={() => navigate("/recording")}
                className="px-5 py-3.5 text-left hover:bg-gray-100 text-[15px] text-gray-900 flex items-center gap-4 font-medium transition-colors"
              >
                {NavIcons.Mic} 녹음
              </button>
              <button
                onClick={() => fileInputRef.current?.click()}
                className="px-5 py-3.5 text-left hover:bg-gray-100 text-[15px] text-gray-900 flex items-center gap-4 font-medium transition-colors"
              >
                {NavIcons.Upload} 파일 업로드
              </button>
            </div>
          )}
          <button
            onClick={(e) => {
              e.stopPropagation();
              setIsPlusFabOpen(!isPlusFabOpen);
              setIsMenuFabOpen(false);
            }}
            className={`w-14 h-14 rounded-full shadow-lg shadow-brand-500/30 flex items-center justify-center transition-all duration-300 active:scale-95 hover-3d ${isPlusFabOpen ? "bg-gray-900 rotate-45 text-white" : "bg-brand-500 text-white hover:bg-brand-600"}`}
          >
            {NavIcons.Plus}
          </button>
        </div>
      </div>
    </>
  );
};
