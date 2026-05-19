import React, { useEffect, useState } from "react";
import { Eye, EyeOff, Lock } from "lucide-react";
import { useForm } from "react-hook-form";
import { useNavigate, useSearchParams } from "react-router-dom";
import {
  AuthHeader,
  AuthPrimaryButton,
  AuthResultCard,
  AuthShell,
  AuthTextField,
  SpinnerIcon,
} from "../../components/auth";
import { useResetPassword } from "../../hooks/useResetPassword";
import { validatePasswordDetailed } from "../../utils/formValidation";

interface ResetPasswordFormData {
  password: string;
  confirmPassword: string;
}

export const ResetPasswordPage: React.FC = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const token = searchParams.get("token");
  const [showPassword, setShowPassword] = useState<boolean>(false);
  const { message, setMessage, isLoading, isSuccess, handleConfirmSubmit } =
    useResetPassword();

  const { register, handleSubmit, watch } = useForm<ResetPasswordFormData>({
    defaultValues: {
      password: "",
      confirmPassword: "",
    },
  });

  const passwordValue = watch("password");
  const confirmPasswordValue = watch("confirmPassword");
  const passwordStrength = validatePasswordDetailed(passwordValue || "");

  useEffect(() => {
    if (!isSuccess) return undefined;

    const timer = window.setTimeout(() => {
      navigate("/login");
    }, 3000);

    return () => window.clearTimeout(timer);
  }, [isSuccess, navigate]);

  const onSubmit = handleSubmit((data: ResetPasswordFormData): void => {
    if (!token) {
      setMessage({ text: "유효하지 않은 링크입니다.", type: "error" });
      return;
    }

    if (!passwordStrength.isValid) {
      setMessage({
        text: "비밀번호는 8자 이상, 영문, 숫자, 특수문자를 포함해야 합니다.",
        type: "error",
      });
      return;
    }

    if (data.password !== data.confirmPassword) {
      setMessage({ text: "비밀번호가 일치하지 않습니다.", type: "error" });
      return;
    }

    handleConfirmSubmit(token, data.password);
  });

  if (!token) {
    return (
      <AuthShell align="center">
        <div className="flex w-full flex-col gap-4">
          <AuthResultCard
            title="유효하지 않은 링크입니다."
            description="비밀번호 찾기를 다시 시도해 주세요."
          />
          <AuthPrimaryButton type="button" onClick={() => navigate("/find-password")}>
            비밀번호 찾기로 이동
          </AuthPrimaryButton>
        </div>
      </AuthShell>
    );
  }

  return (
    <AuthShell>
      <div className="flex w-full flex-col gap-8">
        <AuthHeader
          showBack
          title={isSuccess ? "비밀번호 변경 완료" : "새 비밀번호 설정"}
          description={
            isSuccess
              ? "비밀번호가 성공적으로 변경되었습니다.\n로그인 페이지로 이동합니다."
              : "새로운 비밀번호를 입력해 주세요."
          }
        />

        {isSuccess ? (
          <div className="flex w-full flex-col gap-8">
            <AuthResultCard title="변경 완료" description="새 비밀번호가 저장되었습니다." />
            <AuthPrimaryButton type="button" onClick={() => navigate("/login")}>
              로그인하러 가기
            </AuthPrimaryButton>
          </div>
        ) : (
          <form onSubmit={onSubmit} className="flex w-full flex-col gap-8">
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

            <div className="flex w-full flex-col gap-3">
              <AuthTextField
                {...register("password", { required: true })}
                type={showPassword ? "text" : "password"}
                autoComplete="new-password"
                placeholder="새 비밀번호"
                icon={<Lock className="h-5 w-5" aria-hidden="true" />}
                trailing={
                  <button
                    type="button"
                    onClick={() => setShowPassword((current) => !current)}
                    aria-label={showPassword ? "비밀번호 숨기기" : "비밀번호 보기"}
                  >
                    {showPassword ? (
                      <EyeOff className="h-4 w-4" aria-hidden="true" />
                    ) : (
                      <Eye className="h-4 w-4" aria-hidden="true" />
                    )}
                  </button>
                }
              />
              <AuthTextField
                {...register("confirmPassword", { required: true })}
                type={showPassword ? "text" : "password"}
                autoComplete="new-password"
                placeholder="비밀번호 확인"
                icon={<Lock className="h-5 w-5" aria-hidden="true" />}
                error={
                  confirmPasswordValue && passwordValue !== confirmPasswordValue
                    ? "비밀번호가 일치하지 않습니다."
                    : undefined
                }
              />
            </div>

            <AuthPrimaryButton type="submit" disabled={isLoading}>
              {isLoading ? (
                <span className="flex items-center gap-2">
                  <SpinnerIcon />
                  처리 중...
                </span>
              ) : (
                "비밀번호 변경하기"
              )}
            </AuthPrimaryButton>
          </form>
        )}
      </div>
    </AuthShell>
  );
};
