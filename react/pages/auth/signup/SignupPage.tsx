import { useEffect, useReducer, useState } from "react";
import { ChevronRight, Eye, EyeOff, Lock, Mail } from "lucide-react";
import { useForm } from "react-hook-form";
import { useNavigate } from "react-router-dom";
import {
  AgreementCard,
  AgreementItem,
  CheckIcon,
  AuthHeader,
  AuthPrimaryButton,
  AuthShell,
  AuthTextField,
  SpinnerIcon,
} from "../../../components/auth";
import {
  useSendVerificationCode,
  useSignup,
  useVerifyEmail,
} from "../../../hooks/useSignup";
import { SignupRequest } from "../../../types";
import { validatePasswordDetailed } from "../../../utils/formValidation";
import {
  SIGNUP_POLICY_TYPES,
  getPolicyLabel,
} from "../../policies/policyCatalog";
import { PolicyInlineLink } from "../../policies/components/PolicyInlineLink";
import { PolicyType } from "../../policies/types";

type Step = "terms" | "email" | "verification" | "password" | "complete";
type AgreementKey = "terms" | "privacy" | "age" | "marketing";

interface SignupState {
  step: Step;
  email: string;
  timeLeft: number;
  terms: boolean;
  privacy: boolean;
  age: boolean;
  marketing: boolean;
}

interface AgreementsState {
  all: boolean;
  terms: boolean;
  privacy: boolean;
  age: boolean;
  marketing: boolean;
}

type SignupAction =
  | { type: "SET_EMAIL"; email: string }
  | { type: "GO_TO_EMAIL"; agreements: AgreementsState }
  | { type: "GO_TO_VERIFICATION" }
  | { type: "GO_TO_PASSWORD" }
  | { type: "GO_TO_COMPLETE" }
  | { type: "TICK_TIMER" }
  | { type: "RESET_TIMER" }
  | { type: "TIMEOUT" };

interface EmailFormData {
  email: string;
}

interface VerificationFormData {
  code: string;
}

interface PasswordFormData {
  password: string;
  confirmPassword: string;
}

interface FormMessage {
  text: string;
  type: "error" | "success";
}

const initialState: SignupState = {
  step: "terms",
  email: "",
  timeLeft: 180,
  terms: false,
  privacy: false,
  age: false,
  marketing: false,
};

const initialAgreements: AgreementsState = {
  all: false,
  terms: false,
  privacy: false,
  age: false,
  marketing: false,
};

function signupReducer(state: SignupState, action: SignupAction): SignupState {
  switch (action.type) {
    case "SET_EMAIL":
      return { ...state, email: action.email };
    case "GO_TO_EMAIL":
      return {
        ...state,
        step: "email",
        terms: action.agreements.terms,
        privacy: action.agreements.privacy,
        age: action.agreements.age,
        marketing: action.agreements.marketing,
      };
    case "GO_TO_VERIFICATION":
      return { ...state, step: "verification", timeLeft: 180 };
    case "GO_TO_PASSWORD":
      return { ...state, step: "password" };
    case "GO_TO_COMPLETE":
      return { ...state, step: "complete" };
    case "TICK_TIMER":
      return { ...state, timeLeft: Math.max(0, state.timeLeft - 1) };
    case "RESET_TIMER":
      return { ...state, timeLeft: 180 };
    case "TIMEOUT":
      return initialState;
    default:
      return state;
  }
}

function formatTime(seconds: number): string {
  const minutes = Math.floor(seconds / 60);
  const remainingSeconds = seconds % 60;
  return `${minutes.toString().padStart(2, "0")}:${remainingSeconds.toString().padStart(2, "0")}`;
}

function resolveErrorMessage(error: unknown, fallback: string): string {
  if (typeof error === "object" && error !== null && "response" in error) {
    const responseError = error as { response?: { data?: { message?: string } } };
    return responseError.response?.data?.message ?? fallback;
  }

  if (error instanceof Error) {
    return error.message;
  }

  return fallback;
}

function getAgreementLabel(policyType: PolicyType): string {
  if (policyType === "age") {
    return "[필수] 만 14세 이상입니다";
  }

  const requiredLabel = policyType === "marketing" ? "[선택]" : "[필수]";
  return `${requiredLabel} ${getPolicyLabel(policyType)}`;
}

export function SignupPage(): React.ReactElement {
  const navigate = useNavigate();
  const [state, dispatch] = useReducer(signupReducer, initialState);
  const [agreements, setAgreements] = useState<AgreementsState>(initialAgreements);
  const [showPassword, setShowPassword] = useState<boolean>(false);
  const [message, setMessage] = useState<FormMessage | null>(null);

  const { mutate: sendCode, isPending: isSendingCode } = useSendVerificationCode();
  const { mutate: verifyCode, isPending: isVerifying } = useVerifyEmail();
  const { mutate: signup, isPending: isSigningUp } = useSignup();

  const emailForm = useForm<EmailFormData>({ defaultValues: { email: "" } });
  const verificationForm = useForm<VerificationFormData>({
    defaultValues: { code: "" },
  });
  const passwordForm = useForm<PasswordFormData>({
    defaultValues: { password: "", confirmPassword: "" },
  });

  const passwordValue = passwordForm.watch("password");
  const confirmPasswordValue = passwordForm.watch("confirmPassword");
  const passwordStrength = validatePasswordDetailed(passwordValue || "");
  const requiredAgreementsChecked =
    agreements.terms && agreements.privacy && agreements.age;
  const verificationError =
    state.step === "verification" && message?.type === "error" ? message.text : undefined;

  useEffect(() => {
    setMessage(null);
  }, [state.step]);

  useEffect(() => {
    if (state.step !== "verification") return undefined;

    if (state.timeLeft === 0) {
      setMessage({ text: "인증 시간이 초과되었습니다. 다시 시도해주세요.", type: "error" });
      dispatch({ type: "TIMEOUT" });
      return undefined;
    }

    const timer = window.setInterval(() => {
      dispatch({ type: "TICK_TIMER" });
    }, 1000);

    return () => window.clearInterval(timer);
  }, [state.step, state.timeLeft]);

  const handleAllAgreementsChange = (checked: boolean): void => {
    setAgreements({
      all: checked,
      terms: checked,
      privacy: checked,
      age: checked,
      marketing: checked,
    });
  };

  const handleAgreementChange = (key: string, checked: boolean): void => {
    const agreementKey = key as AgreementKey;
    const nextAgreements: AgreementsState = { ...agreements, [agreementKey]: checked };
    nextAgreements.all =
      nextAgreements.terms &&
      nextAgreements.privacy &&
      nextAgreements.age &&
      nextAgreements.marketing;
    setAgreements(nextAgreements);
  };

  const handleTermsSubmit = (): void => {
    if (!requiredAgreementsChecked) {
      setMessage({ text: "필수 약관에 동의해주세요.", type: "error" });
      return;
    }

    dispatch({ type: "GO_TO_EMAIL", agreements });
    window.scrollTo(0, 0);
  };

  const handleEmailSubmit = emailForm.handleSubmit((data: EmailFormData): void => {
    dispatch({ type: "SET_EMAIL", email: data.email });
    sendCode(data.email, {
      onSuccess: () => {
        dispatch({ type: "GO_TO_VERIFICATION" });
        dispatch({ type: "RESET_TIMER" });
        setMessage({ text: "인증번호가 이메일로 발송되었습니다.", type: "success" });
      },
      onError: (error: unknown) => {
        setMessage({
          text: resolveErrorMessage(error, "인증번호 전송에 실패했습니다."),
          type: "error",
        });
      },
    });
  });

  const handleVerificationSubmit = verificationForm.handleSubmit(
    (data: VerificationFormData): void => {
      if (state.timeLeft === 0) {
        setMessage({ text: "인증 시간이 만료되었습니다. 다시 시도해주세요.", type: "error" });
        dispatch({ type: "TIMEOUT" });
        return;
      }

      verifyCode(
        { email: state.email, code: data.code },
        {
          onSuccess: () => {
            setMessage({ text: "인증되었습니다.", type: "success" });
            dispatch({ type: "GO_TO_PASSWORD" });
          },
          onError: (error: unknown) => {
            setMessage({
              text: resolveErrorMessage(error, "인증번호가 올바르지 않습니다."),
              type: "error",
            });
          },
        },
      );
    },
  );

  const handlePasswordSubmit = passwordForm.handleSubmit(
    (data: PasswordFormData): void => {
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

      const signupData: SignupRequest = {
        email: state.email,
        password: data.password,
        name: state.email.split("@")[0] || "User",
        termsOfService: state.terms,
        privacyPolicy: state.privacy,
        over14: state.age,
        marketingOptIn: state.marketing,
      };

      signup(signupData, {
        onSuccess: () => dispatch({ type: "GO_TO_COMPLETE" }),
        onError: (error: unknown) => {
          setMessage({
            text: `회원가입 실패: ${resolveErrorMessage(error, "회원가입에 실패했습니다.")}`,
            type: "error",
          });
        },
      });
    },
  );

  const handleResendCode = (): void => {
    dispatch({ type: "RESET_TIMER" });
    verificationForm.reset();
    sendCode(state.email, {
      onSuccess: () => setMessage({ text: "인증번호가 재발송되었습니다.", type: "success" }),
      onError: (error: unknown) => {
        setMessage({
          text: resolveErrorMessage(error, "인증번호 재발송 실패"),
          type: "error",
        });
      },
    });
  };

  const agreementItems: Array<AgreementItem> = SIGNUP_POLICY_TYPES.map((policyType) => ({
    id: policyType,
    label: getAgreementLabel(policyType),
    checked: agreements[policyType],
    required: policyType !== "marketing",
    detail: (
      <PolicyInlineLink
        policyType={policyType}
        className="flex h-6 w-6 items-center justify-center text-[#cdd5df]"
      >
        <ChevronRight className="h-4 w-4" aria-hidden="true" />
        <span className="sr-only">약관 보기</span>
      </PolicyInlineLink>
    ),
  }));

  return (
    <AuthShell>
      <div className="flex w-full flex-col gap-8">
        {state.step !== "complete" && (
          <AuthHeader
            showBack
            onBack={
              state.step === "terms"
                ? undefined
                : (): void => {
                    // 가입 중간 단계는 페이지 이동보다 입력 플로우 초기화가 사용자의 현재 작업을 안전하게 되돌린다.
                    dispatch({ type: "TIMEOUT" });
                  }
            }
            title={
              state.step === "terms"
                ? "약관 동의"
                : state.step === "email"
                  ? "이메일 입력"
                  : state.step === "verification"
                    ? "회원가입"
                    : "비밀번호 설정"
            }
            description={
              state.step === "terms"
                ? "서비스 이용을 위해 약관에 동의해주세요."
                : state.step === "email"
                  ? "회원가입을 위해 이메일을 입력해주세요."
                  : state.step === "verification"
                    ? "이메일로 받은 인증번호를 입력하세요"
                    : "안전한 비밀번호를 설정해주세요."
            }
          />
        )}

        {message && !verificationError && (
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

        {state.step === "terms" && (
          <div className="flex w-full flex-col gap-8">
            <AgreementCard
              allChecked={agreements.all}
              items={agreementItems}
              onAllChange={handleAllAgreementsChange}
              onItemChange={handleAgreementChange}
            />
            <AuthPrimaryButton
              type="button"
              disabled={!requiredAgreementsChecked}
              onClick={handleTermsSubmit}
            >
              다음
            </AuthPrimaryButton>
          </div>
        )}

        {state.step === "email" && (
          <form onSubmit={handleEmailSubmit} className="flex w-full flex-col gap-8">
            <AuthTextField
              {...emailForm.register("email", { required: true })}
              type="email"
              autoComplete="email"
              placeholder="이메일"
              icon={<Mail className="h-5 w-5" aria-hidden="true" />}
            />
            <AuthPrimaryButton type="submit" disabled={isSendingCode}>
              {isSendingCode ? "전송 중..." : "인증번호 받기"}
            </AuthPrimaryButton>
          </form>
        )}

        {state.step === "verification" && (
          <div className="flex w-full flex-col gap-8">
            <form onSubmit={handleVerificationSubmit} className="flex w-full flex-col gap-8">
              <label className="flex w-full flex-col gap-[0.375rem]">
                <span className="text-[0.875rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#4b5565]">
                  인증번호
                </span>
                <span
                  className={`flex h-[2.75rem] w-full items-center rounded-lg border bg-white px-[0.875rem] py-3 shadow-[0_1px_2px_0_rgba(16,24,40,0.05)] ${
                    verificationError ? "border-[#ff5a5f]" : "border-[#e3e8ef]"
                  }`}
                >
                  <input
                    {...verificationForm.register("code", { required: true })}
                    inputMode="numeric"
                    maxLength={6}
                    autoComplete="one-time-code"
                    placeholder="인증번호"
                    className="min-w-0 flex-1 bg-transparent text-[1rem] font-normal leading-[1.28] tracking-[-0.02em] text-[#121926] outline-none placeholder:text-[#9aa4b2]"
                  />
                  <span className="ml-3 shrink-0 text-[0.75rem] font-normal leading-[1.28] tracking-[-0.02em] text-[#2b7fff]">
                    {formatTime(state.timeLeft)}
                  </span>
                </span>
                {verificationError && (
                  <span className="text-[0.75rem] font-normal leading-[1.28] tracking-[-0.02em] text-[#ff5a5f]">
                    {verificationError}
                  </span>
                )}
              </label>
              <AuthPrimaryButton type="submit" disabled={isVerifying}>
                {isVerifying ? "확인 중..." : "인증하기"}
              </AuthPrimaryButton>
              <button
                type="button"
                onClick={handleResendCode}
                className="text-center text-[0.875rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#4b5565]"
              >
                인증번호 재발송
              </button>
            </form>
          </div>
        )}

        {state.step === "password" && (
          <form onSubmit={handlePasswordSubmit} className="flex w-full flex-col gap-8">
            <div className="flex w-full flex-col gap-3">
              <AuthTextField
                {...passwordForm.register("password", { required: true })}
                type={showPassword ? "text" : "password"}
                autoComplete="new-password"
                placeholder="비밀번호"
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
                {...passwordForm.register("confirmPassword", { required: true })}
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
            <AuthPrimaryButton type="submit" disabled={isSigningUp}>
              {isSigningUp ? (
                <span className="flex items-center gap-2">
                  <SpinnerIcon />
                  가입 중...
                </span>
              ) : (
                "회원가입 완료"
              )}
            </AuthPrimaryButton>
          </form>
        )}

        {state.step === "complete" && (
          <div className="flex min-h-[calc(100vh-3rem)] w-full flex-col justify-center pt-[2rem]">
            <div className="flex w-full flex-col items-center text-center">
              <span
                data-testid="auth-complete-check-icon"
                className="flex h-[2.25rem] w-[2.25rem] items-center justify-center rounded-full bg-[#2b7fff] text-white"
              >
                <CheckIcon className="h-[1.25rem] w-[1.25rem]" />
              </span>
              <h1 className="mt-[1.25rem] text-[1.375rem] font-semibold leading-[1.28] tracking-[-0.02em] text-[#121926]">
                회원가입 완료
              </h1>
              <p className="mt-[0.75rem] text-[0.9375rem] font-medium leading-[1.5] tracking-[-0.02em] text-[#697586]">
                로그인하여 미팅플로우를 이용하실 수 있습니다.
              </p>
            </div>
            <AuthPrimaryButton
              type="button"
              className="mt-[3.875rem]"
              onClick={() => navigate("/main")}
            >
              회의록 서비스 바로가기
            </AuthPrimaryButton>
          </div>
        )}
      </div>
    </AuthShell>
  );
}
