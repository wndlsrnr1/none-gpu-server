
import React, { useState } from 'react';
/* Fix: Import useNavigate from react-router */
import { useNavigate } from 'react-router';
import { useSignupFlow } from '../../hooks/useSignup';
import { Button } from '../../components/Components';

// --- Icons ---
const Icons = {
  Check: () => (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={3}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M4.5 12.75l6 6 9-13.5" />
    </svg>
  ),
  Eye: () => (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M2.036 12.322a1.012 1.012 0 010-.639C3.423 7.51 7.36 4.5 12 4.5c4.638 0 8.573 3.007 9.963 7.178.07.207.07.431 0 .639C20.577 16.49 16.64 19.5 12 19.5c-4.638 0-8.573-3.007-9.963-7.178z" />
      <path strokeLinecap="round" strokeLinejoin="round" d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" />
    </svg>
  ),
  EyeSlash: () => (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M3.98 8.223A10.477 10.477 0 001.934 12C3.226 16.338 7.244 19.5 12 19.5c.993 0 1.953-.138 2.863-.395M6.228 6.228A10.45 10.45 0 0112 4.5c4.756 0 8.773 3.162 10.065 7.498a10.523 10.523 0 01-4.293 5.774M6.228 6.228L3 3m3.228 3.228l3.65 3.65m7.894 7.894L21 21m-3.228-3.228l-3.65-3.65m0 0a3 3 0 10-4.243-4.243m4.242 4.242L9.88 9.88" />
    </svg>
  ),
  Mail: () => (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M21.75 6.75v10.5a2.25 2.25 0 01-2.25 2.25h-15a2.25 2.25 0 01-2.25-2.25V6.75m19.5 0A2.25 2.25 0 0019.5 4.5h-15a2.25 2.25 0 00-2.25 2.25m19.5 0v.243a2.25 2.25 0 01-1.07 1.916l-7.5 4.615a2.25 2.25 0 01-2.36 0L3.32 8.91a2.25 2.25 0 01-1.07-1.916V6.75" />
    </svg>
  ),
  Lock: () => (
    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M16.5 10.5V6.75a4.5 4.5 0 10-9 0v3.75m-.75 11.25h10.5a2.25 2.25 0 002.25-2.25v-6.75a2.25 2.25 0 00-2.25-2.25H6.75a2.25 2.25 0 00-2.25 2.25v6.75a2.25 2.25 0 002.25 2.25z" />
    </svg>
  ),
  Doc: () => (
    <svg className="w-8 h-8" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={1.5}>
       <path strokeLinecap="round" strokeLinejoin="round" d="M19.5 14.25v-2.625a3.375 3.375 0 00-3.375-3.375h-1.5A1.125 1.125 0 0113.5 7.125v-1.5a3.375 3.375 0 00-3.375-3.375H8.25m2.25 0H5.625c-.621 0-1.125.504-1.125 1.125v17.25c0 .621.504 1.125 1.125 1.125h12.75c.621 0 1.125-.504 1.125-1.125V11.25a9 9 0 00-9-9z" />
    </svg>
  )
};

// --- Components ---

const StepIndicator: React.FC<{ currentStep: number }> = ({ currentStep }) => {
  return (
    <div className="flex items-center justify-center gap-2 mb-10 w-full px-4">
      {[1, 2, 3, 4].map((step, idx) => (
        <React.Fragment key={step}>
          <div
            className={`w-8 h-8 rounded-full flex items-center justify-center text-xs font-bold transition-all duration-300 ${
              currentStep === step 
                ? 'bg-brand-500 text-white scale-110 shadow-lg shadow-brand-500/30' 
                : currentStep > step 
                  ? 'bg-green-500 text-white' 
                  : 'bg-gray-100 text-gray-400'
            }`}
          >
            {currentStep > step ? <Icons.Check /> : step}
          </div>
          {idx < 3 && (
            <div className={`flex-1 h-0.5 max-w-[40px] transition-colors duration-300 ${currentStep > step ? 'bg-green-500' : 'bg-gray-200'}`}></div>
          )}
        </React.Fragment>
      ))}
    </div>
  );
};

export const SignupPage: React.FC = () => {
  const navigate = useNavigate();
  const {
    state,
    updateField,
    handleTermChange,
    handleAllTermsChange,
    handleEmailSubmit,
    handleCodeSubmit,
    handlePasswordSubmit,
    nextStep,
    timer,
    timerValue,
    isLoading,
    isSuccess
  } = useSignupFlow();

  const [showPassword, setShowPassword] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);

  // Success View
  if (isSuccess) {
    return (
      <div className="min-h-screen bg-[#F2F2F7] flex flex-col items-center justify-center p-6 relative overflow-hidden">
         <div className="w-full max-w-[360px] animate-enter">
            <div className="bg-white rounded-[28px] p-8 shadow-xl text-center">
               <div className="w-20 h-20 bg-green-50 text-green-500 rounded-full flex items-center justify-center mx-auto mb-6 text-4xl shadow-sm">
                 🎉
               </div>
               <h2 className="text-2xl font-black text-gray-900 mb-2">회원가입 완료!</h2>
               <p className="text-gray-500 mb-8">
                 <span className="font-bold text-gray-900">{state.email}</span> 님<br/>
                 Core Meet에 오신 것을 환영합니다.
               </p>
               <Button onClick={() => navigate('/login')} className="w-full h-14 text-lg font-bold rounded-[18px]">
                 로그인 페이지로 이동
               </Button>
            </div>
         </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#F2F2F7] flex flex-col items-center p-6 relative overflow-x-hidden">
      {/* Background Decor */}
      <div className="absolute top-[-10%] right-[-5%] w-[400px] h-[400px] bg-brand-400/5 rounded-full blur-[100px] pointer-events-none"></div>

      <div className="w-full max-w-[400px] flex flex-col mt-4">
        {/* Header */}
          <div className="relative text-center mb-8">
              <button
                  onClick={() => navigate('/login')}
                  className="absolute left-0 top-0 text-gray-400 hover:text-gray-900 transition-colors p-2 -ml-2 rounded-full hover:bg-black/5"
              >
                  <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
                      <path strokeLinecap="round" strokeLinejoin="round" d="M15.75 19.5L8.25 12l7.5-7.5"/>
                  </svg>
              </button>

              <img src="coremeetlog.png" style={{height: 28 + 'px'}}/>
              {/*<div className="flex items-center justify-center gap-1.5 mb-1 text-xl font-extrabold tracking-tight">*/}
              {/*   <span className="text-[#1E293B]">CORE</span>*/}
              {/*   <span className="text-[#FFA500]">MEET</span>*/}
              {/*</div>*/}

              {/* Dynamic Titles */}
              <h1 className="text-[24px] font-extrabold text-gray-900 tracking-tight">
                  {state.step === 1 ? '회원가입' :
                      state.step === 2 ? '회원가입' :
                          state.step === 3 ? '회원가입' : '회원가입'}
              </h1>
              <p className="text-[14px] text-gray-500 mt-1 font-medium">
                  {state.step === 1 ? 'Core Meet에 오신 것을 환영합니다' :
                      state.step === 2 ? '이메일 주소를 입력하세요' :
                          state.step === 3 ? '이메일로 받은 인증번호를 입력하세요' : '안전한 비밀번호를 설정하세요'}
              </p>
          </div>

          {state.step > 1 && <StepIndicator currentStep={state.step} />}

        {/* --- STEP 1: Terms --- */}
        {state.step === 1 && (
          <div className="animate-enter w-full">
            <div className="bg-white rounded-[24px] p-8 text-center mb-6 shadow-ios border border-white">
                <div className="w-16 h-16 bg-brand-50 text-brand-500 rounded-full flex items-center justify-center mx-auto mb-4 text-2xl shadow-sm">
                   <Icons.Doc />
                </div>
                <h3 className="text-[18px] font-bold text-gray-900 mb-2">이용약관 확인</h3>
                <p className="text-[14px] text-gray-500 leading-relaxed">
                   Core Meet의 이용약관과 개인정보 처리방침을<br/>확인하고 동의해주세요.
                </p>
            </div>

            <div className="bg-white rounded-[24px] p-6 shadow-ios border border-white mb-6">
                <label className="flex items-center gap-3 p-3 bg-gray-50 rounded-xl mb-4 cursor-pointer hover:bg-gray-100 transition-colors">
                   <input
                     type="checkbox"
                     className="w-5 h-5 rounded border-gray-300 text-brand-500 focus:ring-brand-500"
                     checked={state.terms.service && state.terms.privacy && state.terms.marketing}
                     onChange={(e) => handleAllTermsChange(e.target.checked)}
                   />
                   <span className="text-[15px] font-bold text-gray-900">모든 약관에 동의합니다</span>
                </label>

                <div className="space-y-4 px-1">
                   {[
                     { key: 'service', label: '이용약관 동의 (필수)' },
                     { key: 'privacy', label: '개인정보 처리방침 동의 (필수)' },
                     { key: 'marketing', label: '마케팅 정보 수신 동의 (선택)' }
                   ].map((item) => (
                      <div key={item.key} className="flex items-center justify-between">
                         <label className="flex items-center gap-3 cursor-pointer group">
                            <input
                              type="checkbox"
                              className="w-5 h-5 rounded border-gray-300 text-brand-500 focus:ring-brand-500"
                              checked={state.terms[item.key as keyof typeof state.terms]}
                              onChange={() => handleTermChange(item.key as any)}
                            />
                            <span className="text-[14px] text-gray-600 group-hover:text-gray-900 transition-colors">{item.label}</span>
                         </label>
                         <button className="text-[12px] text-gray-400 underline hover:text-gray-600">보기</button>
                      </div>
                   ))}
                </div>
            </div>

            <Button
              onClick={nextStep}
              disabled={!state.terms.service || !state.terms.privacy}
              className={`w-full h-14 text-[16px] font-bold rounded-[18px] shadow-lg transition-all ${
                (!state.terms.service || !state.terms.privacy) 
                  ? 'bg-gray-200 text-gray-400 shadow-none cursor-not-allowed' 
                  : 'bg-brand-500 text-white shadow-brand-500/30 hover:bg-brand-600'
              }`}
            >
              다음 단계로 이동
            </Button>
          </div>
        )}

        {/* --- STEP 2: Email --- */}
        {state.step === 2 && (
          <div className="animate-enter w-full flex flex-col gap-6">
            <div className="space-y-1.5">
               <label className="text-[12px] font-bold text-gray-400 uppercase tracking-wider ml-1">이메일 주소</label>
               <div className="relative">
                  <div className="absolute left-5 top-1/2 -translate-y-1/2 text-gray-400">
                    <Icons.Mail />
                  </div>
                  <input
                      type="email"
                      value={state.email}
                      onChange={(e) => updateField('email', e.target.value)}
                      placeholder="example@email.com"
                      className="w-full h-14 bg-white border border-gray-200 rounded-[18px] pl-12 pr-6 text-gray-900 focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500 shadow-sm transition-all text-[15px] font-medium"
                   />
               </div>
            </div>

            <Button
              onClick={handleEmailSubmit}
              disabled={!state.email || isLoading}
              className={`w-full h-14 text-[16px] font-bold rounded-[18px] shadow-lg transition-all ${
                !state.email || isLoading
                  ? 'bg-gray-200 text-gray-400 shadow-none cursor-not-allowed' 
                  : 'bg-brand-500 text-white shadow-brand-500/30 hover:bg-brand-600'
              }`}
            >
              {isLoading ? '전송 중...' : '인증번호 받기'}
            </Button>
          </div>
        )}

        {/* --- STEP 3: Verification --- */}
        {state.step === 3 && (
          <div className="animate-enter w-full flex flex-col gap-6">
             {/* Timer Banner */}
             <div className="bg-brand-50 text-brand-600 rounded-[18px] p-4 text-center font-bold text-[15px] flex items-center justify-center gap-2">
                <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}><path strokeLinecap="round" strokeLinejoin="round" d="M12 6v6h4.5m4.5 0a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>
                남은 시간: <span className={`${timerValue < 60 ? 'text-red-500' : 'text-brand-600'}`}>{timer}</span>
             </div>

             <div className="space-y-1.5">
                <div className="flex justify-between items-end px-1 mb-1">
                   <label className="text-[12px] font-bold text-gray-400 uppercase tracking-wider">인증번호</label>
                   <span className="text-[11px] text-gray-500">{state.email}로 발송됨</span>
                </div>
                <input
                   value={state.verificationCode}
                   onChange={(e) => updateField('verificationCode', e.target.value)}
                   placeholder="6자리 인증번호"
                   className="w-full h-14 bg-white border border-brand-500 ring-4 ring-brand-500/10 rounded-[18px] px-6 text-gray-900 text-center text-[20px] tracking-widest font-bold focus:outline-none shadow-sm transition-all"
                   maxLength={6}
                />
             </div>

             <Button
               onClick={handleCodeSubmit}
               disabled={!state.verificationCode || isLoading}
               className={`w-full h-14 text-[16px] font-bold rounded-[18px] shadow-lg transition-all ${
                 !state.verificationCode || isLoading
                   ? 'bg-gray-200 text-gray-400 shadow-none cursor-not-allowed' 
                   : 'bg-brand-500 text-white shadow-brand-500/30 hover:bg-brand-600'
               }`}
             >
               {isLoading ? '확인 중...' : '인증번호 확인'}
             </Button>

             <button onClick={() => handleEmailSubmit()} className="text-[13px] text-brand-500 font-bold hover:text-brand-600 transition-colors">
               인증번호 재발송
             </button>
          </div>
        )}

        {/* --- STEP 4: Password --- */}
        {state.step === 4 && (
          <div className="animate-enter w-full flex flex-col gap-6">
             <div className="space-y-1.5">
                <label className="text-[12px] font-bold text-gray-400 uppercase tracking-wider ml-1">비밀번호</label>
                <div className="relative">
                   <div className="absolute left-5 top-1/2 -translate-y-1/2 text-gray-400">
                     <Icons.Lock />
                   </div>
                   <input
                       type={showPassword ? "text" : "password"}
                       value={state.password}
                       onChange={(e) => updateField('password', e.target.value)}
                       placeholder="비밀번호 입력"
                       className="w-full h-14 bg-white border border-gray-200 rounded-[18px] pl-12 pr-12 text-gray-900 focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500 shadow-sm transition-all text-[15px] font-medium"
                    />
                    <button
                      onClick={() => setShowPassword(!showPassword)}
                      className="absolute right-4 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600 p-1"
                    >
                       {showPassword ? <Icons.EyeSlash /> : <Icons.Eye />}
                    </button>
                </div>
                <p className="text-[11px] text-gray-400 pl-1">영문, 숫자, 특수문자를 포함하여 8자 이상</p>
             </div>

             <div className="space-y-1.5">
                <label className="text-[12px] font-bold text-gray-400 uppercase tracking-wider ml-1">비밀번호 확인</label>
                <div className="relative">
                   <div className="absolute left-5 top-1/2 -translate-y-1/2 text-gray-400">
                     <Icons.Lock />
                   </div>
                   <input
                       type={showConfirm ? "text" : "password"}
                       value={state.passwordConfirm}
                       onChange={(e) => updateField('passwordConfirm', e.target.value)}
                       placeholder="비밀번호 확인"
                       className={`w-full h-14 bg-white border rounded-[18px] pl-12 pr-12 text-gray-900 focus:outline-none focus:ring-2 shadow-sm transition-all text-[15px] font-medium ${
                         state.passwordConfirm && state.password !== state.passwordConfirm 
                           ? 'border-red-300 focus:ring-red-500/20 focus:border-red-500' 
                           : 'border-gray-200 focus:ring-brand-500/20 focus:border-brand-500'
                       }`}
                    />
                    <button
                      onClick={() => setShowConfirm(!showConfirm)}
                      className="absolute right-4 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600 p-1"
                    >
                       {showConfirm ? <Icons.EyeSlash /> : <Icons.Eye />}
                    </button>
                </div>
                {state.passwordConfirm && state.password !== state.passwordConfirm && (
                   <p className="text-[11px] text-red-500 pl-1 font-bold">비밀번호가 일치하지 않습니다.</p>
                )}
             </div>

             <Button
               onClick={handlePasswordSubmit}
               disabled={!state.password || state.password !== state.passwordConfirm || isLoading}
               className={`w-full h-14 text-[16px] font-bold rounded-[18px] shadow-lg transition-all ${
                 !state.password || state.password !== state.passwordConfirm || isLoading
                   ? 'bg-gray-200 text-gray-400 shadow-none cursor-not-allowed' 
                   : 'bg-brand-500 text-white shadow-brand-500/30 hover:bg-brand-600'
               }`}
             >
               {isLoading ? '처리 중...' : '회원가입 완료'}
             </Button>
          </div>
        )}

      </div>
    </div>
  );
};
