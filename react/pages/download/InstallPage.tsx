
import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router';
import { BrandLogo, Button, Card } from '../../components/Components';

// Icons for guides
const Icons = {
  Share: () => (
    <svg className="w-6 h-6 text-brand-500" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M3 16.5v2.25A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75V16.5m-13.5-9L12 3m0 0l4.5 4.5M12 3v13.5" />
    </svg>
  ),
  PlusSquare: () => (
    <svg className="w-6 h-6 text-brand-500" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M12 4.5v15m7.5-7.5h-15" />
    </svg>
  ),
  Check: () => (
    <svg className="w-12 h-12 text-green-500" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M9 12.75L11.25 15 15 9.75M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  Download: () => (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2.5}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M3 16.5v2.25A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75V16.5M16.5 12 12 16.5m0 0L7.5 12m4.5 4.5V3" />
    </svg>
  ),
  Desktop: () => (
    <svg className="w-6 h-6 text-gray-400" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M9 17.25v1.007a3 3 0 01-.879 2.122L7.5 21h9l-.621-.621A3 3 0 0115 18.257V17.25m6-12V15a2.25 2.25 0 01-2.25 2.25H5.25A2.25 2.25 0 013 15V5.25m18 0A2.25 2.25 0 0018.75 3H5.25A2.25 2.25 0 003 5.25m18 0V12a2.25 2.25 0 01-2.25 2.25H5.25A2.25 2.25 0 013 12V5.25" />
    </svg>
  )
};

export const InstallPage: React.FC = () => {
  const navigate = useNavigate();
  const [deferredPrompt, setDeferredPrompt] = useState<any>(null);
  const [isInstalled, setIsInstalled] = useState(false);
  const [platform, setPlatform] = useState<'ios' | 'android' | 'desktop' | 'unknown'>('unknown');

  useEffect(() => {
    // 1. Check if already installed
    if (window.matchMedia('(display-mode: standalone)').matches || (window.navigator as any).standalone === true) {
      setIsInstalled(true);
    }

    // 2. Detect Platform
    const userAgent = window.navigator.userAgent.toLowerCase();
    if (/iphone|ipad|ipod/.test(userAgent)) {
      setPlatform('ios');
    } else if (/android/.test(userAgent)) {
      setPlatform('android');
    } else {
      setPlatform('desktop');
    }

    // 3. Listen for install prompt (Chrome/Android/Edge)
    const handler = (e: Event) => {
      e.preventDefault();
      setDeferredPrompt(e);
    };
    window.addEventListener('beforeinstallprompt', handler);

    return () => window.removeEventListener('beforeinstallprompt', handler);
  }, []);

  const handleInstallClick = async () => {
    if (!deferredPrompt) return;
    deferredPrompt.prompt();
    const { outcome } = await deferredPrompt.userChoice;
    if (outcome === 'accepted') {
      setDeferredPrompt(null);
    }
  };

  const handleBack = () => {
    navigate('/main');
  };

  return (
    <div className="min-h-screen bg-[#F2F2F7] flex flex-col items-center justify-center p-6 relative overflow-hidden">
      {/* Background Decor */}
      <div className="absolute top-[-10%] left-[-5%] w-[500px] h-[500px] bg-brand-400/5 rounded-full blur-[100px] pointer-events-none"></div>
      <div className="absolute bottom-[-10%] right-[-5%] w-[400px] h-[400px] bg-blue-400/5 rounded-full blur-[100px] pointer-events-none"></div>

      <div className="w-full max-w-md relative z-10">

        {/* Header Area */}
        <div className="text-center mb-10 animate-enter">
          <div className="mb-6 flex justify-center">
            <div className="flex flex-col items-center gap-3">
              <img src="coremeetlog.png" style={{height: 28 + 'px'}}/>
              {/*<div className="w-24 h-24 bg-white rounded-[28px] shadow-ios-lg flex items-center justify-center p-4">*/}
              {/*  <BrandLogo size={60} />*/}
              {/*</div>*/}
              {/*<div className="flex font-sans font-extrabold tracking-tight text-2xl select-none">*/}
              {/*  <span className="text-[#1E293B]">CORE</span>*/}
              {/*  <span className="text-[#FFA500] ml-1.5">MEET</span>*/}
              {/*</div>*/}
            </div>
          </div>
          <h1 className="text-2xl font-black text-gray-900 tracking-tight mb-2">
            Core Meet 다운로드
          </h1>
          <p className="text-gray-500 font-medium text-[15px] leading-relaxed">
            앱을 설치하여 더 빠르고 편리하게<br/>회의를 기록하고 관리하세요.
          </p>
        </div>

        {/* --- State: Already Installed --- */}
        {isInstalled && (
          <div className="animate-enter-delay-1">
            <Card className="text-center py-10 shadow-xl border-2 border-white bg-white/80 backdrop-blur-xl">
              <div className="flex justify-center mb-4"><Icons.Check /></div>
              <h3 className="text-lg font-bold text-gray-900 mb-1">설치 완료</h3>
              <p className="text-gray-500 text-sm mb-6">이미 앱이 설치되어 있습니다.</p>
              <Button onClick={handleBack} className="w-full shadow-lg shadow-brand-500/20">앱 열기</Button>
            </Card>
          </div>
        )}

        {/* --- State: iOS Instructions --- */}
        {!isInstalled && platform === 'ios' && (
          <div className="animate-enter-delay-1 space-y-4">
            <div className="bg-white rounded-[24px] p-6 shadow-ios border border-gray-100/50">
              <h3 className="font-bold text-gray-900 mb-4 flex items-center gap-2">
                <span className="w-6 h-6 bg-black text-white rounded-full flex items-center justify-center text-xs">1</span>
                공유 버튼 탭하기
              </h3>
              <div className="flex items-center gap-4 text-sm text-gray-600">
                <div className="w-10 h-10 bg-gray-50 rounded-xl flex items-center justify-center shrink-0">
                  <Icons.Share />
                </div>
                <span>브라우저 하단의 <strong>공유</strong> 아이콘을 눌러주세요.</span>
              </div>
            </div>

            <div className="bg-white rounded-[24px] p-6 shadow-ios border border-gray-100/50">
              <h3 className="font-bold text-gray-900 mb-4 flex items-center gap-2">
                <span className="w-6 h-6 bg-black text-white rounded-full flex items-center justify-center text-xs">2</span>
                홈 화면에 추가
              </h3>
              <div className="flex items-center gap-4 text-sm text-gray-600">
                <div className="w-10 h-10 bg-gray-50 rounded-xl flex items-center justify-center shrink-0">
                  <Icons.PlusSquare />
                </div>
                <span>메뉴에서 <strong>'홈 화면에 추가'</strong>를 선택하세요.</span>
              </div>
            </div>

            <div className="text-center mt-6">
               <button onClick={handleBack} className="text-gray-400 font-medium text-sm hover:text-gray-600 transition-colors">나중에 하기</button>
            </div>
          </div>
        )}

        {/* --- State: Android / Desktop / Installable --- */}
        {!isInstalled && platform !== 'ios' && (
          <div className="animate-enter-delay-1 w-full">
            <Card className="text-center py-8 px-6 shadow-xl border-2 border-white bg-white/80 backdrop-blur-xl mb-6">
               <div className="flex flex-col items-center gap-4 mb-6">
                  {platform === 'desktop' && (
                    <div className="w-16 h-16 bg-gray-50 rounded-full flex items-center justify-center">
                       <Icons.Desktop />
                    </div>
                  )}
                  <ul className="text-left space-y-3 text-[14px] text-gray-600 bg-gray-50 p-5 rounded-2xl w-full">
                    <li className="flex items-center gap-2">
                      <span className="w-1.5 h-1.5 bg-brand-500 rounded-full"></span>
                      별도의 스토어 방문 없이 즉시 설치
                    </li>
                    <li className="flex items-center gap-2">
                      <span className="w-1.5 h-1.5 bg-brand-500 rounded-full"></span>
                      전체 화면으로 몰입감 있는 경험
                    </li>
                    <li className="flex items-center gap-2">
                      <span className="w-1.5 h-1.5 bg-brand-500 rounded-full"></span>
                      오프라인에서도 일부 기능 사용 가능
                    </li>
                  </ul>
               </div>

               {deferredPrompt ? (
                 <Button
                   onClick={handleInstallClick}
                   className="w-full h-14 text-[16px] font-bold shadow-xl shadow-brand-500/30 rounded-[20px] flex items-center justify-center gap-2"
                 >
                   <Icons.Download />
                   앱 설치하기
                 </Button>
               ) : (
                 <div className="space-y-4">
                    <button className="w-full h-14 bg-gray-100 text-gray-400 font-bold rounded-[20px] cursor-not-allowed flex items-center justify-center gap-2">
                       설치 불가 또는 지원되지 않는 브라우저
                    </button>
                    <p className="text-xs text-gray-400">Chrome, Edge 브라우저 사용을 권장합니다.<br/>이미 설치되었거나 브라우저 설정에서 설치해주세요.</p>
                 </div>
               )}
            </Card>

            <div className="text-center">
               <button onClick={handleBack} className="text-gray-400 font-medium text-sm hover:text-gray-600 transition-colors">나중에 하기</button>
            </div>
          </div>
        )}

      </div>
    </div>
  );
};
