import React, { useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  AuthDivider,
  AuthHeader,
  AuthLinkRow,
  AuthPrimaryButton,
  AuthShell,
  AuthTextField,
  SocialLoginButton,
  SocialProvider,
  SpinnerIcon,
  socialProviders,
} from "../../components/auth";
import { Modal } from "../../components/Components";
import { authService } from "../../services/authService";

interface ErrorModalState {
  isOpen: boolean;
  message: string;
}

interface AuthErrorLike {
  isAuthError?: boolean;
  message?: string;
}

function isAuthErrorLike(error: unknown): error is AuthErrorLike {
  return typeof error === "object" && error !== null && "isAuthError" in error;
}

function resolveLoginErrorMessage(error: unknown): string {
  if (error instanceof Error) {
    return error.message;
  }

  return "로그인에 실패했습니다. 유효하지 않은 정보입니다.";
}

export const LoginPage: React.FC = () => {
  const navigate = useNavigate();
  const [email, setEmail] = useState<string>("");
  const [password, setPassword] = useState<string>("");
  const [rememberMe] = useState<boolean>(false);
  const [showPassword, setShowPassword] = useState<boolean>(false);
  const [isLoading, setIsLoading] = useState<boolean>(false);
  const [errorModal, setErrorModal] = useState<ErrorModalState>({
    isOpen: false,
    message: "",
  });
  const [inlineError, setInlineError] = useState<string>("");

  const handleLogin = async (event: React.FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();
    setIsLoading(true);
    setInlineError("");

    try {
      await authService.login({ email, password }, { rememberMe });
      navigate("/main");
    } catch (error: unknown) {
      const message = resolveLoginErrorMessage(error);

      if (isAuthErrorLike(error) && error.isAuthError) {
        setInlineError(message);
      } else {
        setErrorModal({
          isOpen: true,
          message,
        });
      }
    } finally {
      setIsLoading(false);
    }
  };

  const handleSocialLogin = (_provider: SocialProvider): void => {
    alert("준비중입니다");
  };

  return (
    <AuthShell align="center">
      {isLoading && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-white/60">
          <div className="flex h-12 w-12 items-center justify-center rounded-full border border-[#e3e8ef] bg-white text-[#2b7fff]">
            <SpinnerIcon />
          </div>
        </div>
      )}

      <div className="flex w-full flex-col items-center gap-8">
        <section className="flex w-full flex-col items-center gap-6">
          <AuthHeader logo />

          <form onSubmit={handleLogin} autoComplete="on" className="flex w-full flex-col gap-6">
            <div className="flex w-full flex-col gap-3">
              <AuthTextField
                type="email"
                name="username"
                autoComplete="username"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="이메일"
                icon={
                  <img
                    src="/assets/auth/mail-02.svg"
                    alt=""
                    aria-hidden="true"
                    data-testid="auth-input-icon-mail"
                    className="h-5 w-5"
                  />
                }
                required
              />
              <AuthTextField
                type={showPassword ? "text" : "password"}
                name="password"
                autoComplete="current-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                placeholder="비밀번호"
                icon={
                  <img
                    src="/assets/auth/lock-01.svg"
                    alt=""
                    aria-hidden="true"
                    data-testid="auth-input-icon-lock"
                    className="h-5 w-5"
                  />
                }
                trailing={
                  <button
                    type="button"
                    onClick={() => setShowPassword((current) => !current)}
                    aria-label={showPassword ? "비밀번호 숨기기" : "비밀번호 보기"}
                    className="flex h-5 w-5 items-center justify-center"
                  >
                    <img
                      src={
                        showPassword
                          ? "/assets/auth/eye.svg"
                          : "/assets/auth/eye-off.svg"
                      }
                      alt=""
                      aria-hidden="true"
                      data-testid="auth-password-visibility-icon"
                      className="h-4 w-4"
                    />
                  </button>
                }
                required
              />
            </div>

            <div className="flex w-full flex-col items-center gap-4">
              <AuthPrimaryButton type="submit" disabled={isLoading}>
                {isLoading ? "로그인 중..." : "로그인"}
              </AuthPrimaryButton>
              {inlineError && (
                <p className="text-center text-[0.8125rem] font-medium leading-[1.28] tracking-[-0.02em] text-[#f04438]">
                  {inlineError}
                </p>
              )}
              <AuthLinkRow
                items={[
                  { label: "아이디 찾기", onClick: () => navigate("/find-id") },
                  { label: "비밀번호 찾기", onClick: () => navigate("/find-password") },
                  { label: "회원가입", onClick: () => navigate("/signup") },
                ]}
              />
            </div>
          </form>
        </section>

        <section className="flex w-full flex-col items-center gap-4">
          <AuthDivider label="SNS 로그인" />
          <div className="flex items-center justify-center gap-4">
            {socialProviders.map((provider) => (
              <SocialLoginButton
                key={provider}
                provider={provider}
                onClick={handleSocialLogin}
              />
            ))}
          </div>
        </section>
      </div>

      <Modal isOpen={errorModal.isOpen} title="로그인 실패">
        <div className="flex flex-col items-center gap-4">
          <p className="text-center text-[0.9375rem] leading-[1.5] text-[#697586]">
            {errorModal.message}
          </p>
          <AuthPrimaryButton
            type="button"
            onClick={() => setErrorModal({ isOpen: false, message: "" })}
            className="h-12 text-[1rem]"
          >
            확인
          </AuthPrimaryButton>
        </div>
      </Modal>
    </AuthShell>
  );
};
