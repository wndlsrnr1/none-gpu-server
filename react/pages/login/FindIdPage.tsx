import React from "react";
import { Mail, Smartphone } from "lucide-react";
import { useNavigate } from "react-router-dom";
import {
  AuthHeader,
  AuthPrimaryButton,
  AuthResultCard,
  AuthShell,
  AuthTextField,
  SpinnerIcon,
} from "../../components/auth";
import { useFindId } from "../../hooks/useFindId";

export const FindIdPage: React.FC = () => {
  const navigate = useNavigate();
  const {
    email,
    setEmail,
    phoneNumber,
    setPhoneNumber,
    foundId,
    errorMessage,
    handleSubmit,
    handleReset,
    isLoading,
  } = useFindId();

  const isSubmitDisabled = !email || !phoneNumber || isLoading;

  return (
    <AuthShell>
      <div className="flex w-full flex-col gap-8">
        <AuthHeader
          showBack
          title="아이디 찾기"
          description={
            foundId
              ? "회원님의 아이디를 확인해주세요."
              : "가입 시 등록한 이메일과 휴대폰 번호를 입력해주세요."
          }
        />

        {foundId ? (
          <div className="flex w-full flex-col gap-8">
            <AuthResultCard value={foundId} />
            <div className="flex w-full flex-col gap-3">
              <AuthPrimaryButton type="button" onClick={() => navigate("/login")}>
                로그인
              </AuthPrimaryButton>
              <button
                type="button"
                onClick={handleReset}
                className="text-center text-[0.875rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#4b5565]"
              >
                다른 정보로 찾기
              </button>
            </div>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="flex w-full flex-col gap-8">
            <div className="flex w-full flex-col gap-5">
              <AuthTextField
                type="email"
                name="username"
                autoComplete="username"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="이메일"
                icon={<Mail className="h-5 w-5" aria-hidden="true" />}
              />
              <AuthTextField
                value={phoneNumber}
                onChange={(event) => setPhoneNumber(event.target.value)}
                placeholder="휴대폰 번호"
                inputMode="tel"
                icon={<Smartphone className="h-5 w-5" aria-hidden="true" />}
              />
            </div>

            {errorMessage && (
              <p className="text-center text-[0.8125rem] font-medium leading-[1.28] tracking-[-0.02em] text-[#f04438]">
                {errorMessage}
              </p>
            )}

            <AuthPrimaryButton type="submit" disabled={isSubmitDisabled}>
              {isLoading ? (
                <span className="flex items-center gap-2">
                  <SpinnerIcon />
                  확인 중...
                </span>
              ) : (
                "확인"
              )}
            </AuthPrimaryButton>
          </form>
        )}
      </div>
    </AuthShell>
  );
};
