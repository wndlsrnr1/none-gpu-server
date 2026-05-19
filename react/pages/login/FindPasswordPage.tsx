import React from "react";
import { Mail } from "lucide-react";
import { useNavigate } from "react-router-dom";
import {
  AuthHeader,
  AuthPrimaryButton,
  AuthResultCard,
  AuthShell,
  AuthTextField,
  SpinnerIcon,
} from "../../components/auth";
import { useFindPassword } from "../../hooks/useFindPassword";

export const FindPasswordPage: React.FC = () => {
  const navigate = useNavigate();
  const {
    email,
    setEmail,
    message,
    isLoading,
    isSuccess,
    handleRequestSubmit,
    handleRetry,
  } = useFindPassword();

  return (
    <AuthShell>
      <div className="flex w-full flex-col gap-8">
        <AuthHeader
          showBack
          title={isSuccess ? "비밀번호 재설정 링크" : "비밀번호 찾기"}
          description={
            isSuccess
              ? "비밀번호 재설정 링크가 발송되었습니다.\n이메일을 확인해주세요."
              : "가입하신 이메일 주소를 입력해 주세요.\n비밀번호 재설정 링크를 보내드립니다."
          }
        />

        {isSuccess ? (
          <div className="flex w-full flex-col gap-8">
            <AuthResultCard
              title="메일 발송 완료"
              description={`${email}로\n재설정 링크를 보냈습니다.`}
            />
            <div className="flex w-full flex-col gap-3">
              <AuthPrimaryButton type="button" onClick={() => navigate("/login")}>
                로그인으로 돌아가기
              </AuthPrimaryButton>
              <button
                type="button"
                onClick={handleRetry}
                className="text-center text-[0.875rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#4b5565]"
              >
                다시 보내기
              </button>
            </div>
          </div>
        ) : (
          <form onSubmit={handleRequestSubmit} className="flex w-full flex-col gap-8">
            {message && (
              <p
                className={`rounded-lg px-4 py-3 text-center text-[0.875rem] font-semibold leading-[1.28] tracking-[-0.02em] ${
                  message.type === "error"
                    ? "bg-red-50 text-[#f04438]"
                    : "bg-blue-50 text-[#2b7fff]"
                }`}
              >
                {message.text}
              </p>
            )}

            <AuthTextField
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              autoComplete="email"
              placeholder="이메일"
              icon={<Mail className="h-5 w-5" aria-hidden="true" />}
            />

            <AuthPrimaryButton type="submit" disabled={!email || isLoading}>
              {isLoading ? (
                <span className="flex items-center gap-2">
                  <SpinnerIcon />
                  전송 중...
                </span>
              ) : (
                "재설정 링크 보내기"
              )}
            </AuthPrimaryButton>
          </form>
        )}
      </div>
    </AuthShell>
  );
};
