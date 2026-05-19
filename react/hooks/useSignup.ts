import { useEffect, useMemo, useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { authApi } from "../api/modules/auth";
import axiosInstance from "../api/axiosInstance";
import { AuthResponse, SignupRequest } from "../types";
import { saveAuthTokens, saveUserInfo } from "../auth/tokenStorage";

/**
 * 이메일 인증 코드 전송
 */
export function useSendVerificationCode() {
  return useMutation({
    mutationFn: (email: string) => authApi.sendSignupVerification(email),
    onError: (error: any) => {
      console.error("Send verification code failed:", error);
    },
  });
}

/**
 * 이메일 인증 확인
 */
export function useVerifyEmail() {
  return useMutation({
    mutationFn: ({ email, code }: { email: string; code: string }) => 
      authApi.verifySignupCode(email, code),
    onError: (error: any) => {
      console.error("Email verification failed:", error);
    },
  });
}

/**
 * 회원가입
 */
export function useSignup() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (data: SignupRequest) => authApi.signup(data),
    onSuccess: async (data: AuthResponse) => {
      if (data.accessToken) {
        saveAuthTokens(
          {
            accessToken: data.accessToken,
            refreshToken: data.refreshToken,
          },
          "session",
        );
      }

      try {
        console.log("Fetching user profile after signup...");
        const response = await axiosInstance.get("/users/me/profile");
        const backendUser = response.data.body;

        const userInfo = {
          id: String(backendUser.id),
          email: backendUser.email,
          name: backendUser.username || backendUser.name,
          username: backendUser.username,
          phone: backendUser.phone || "",
          credit: backendUser.credit || 0,
          totalMinutes: backendUser.totalMinutes,
          profileImage: backendUser.profileImage,
        };

        saveUserInfo(userInfo);
        queryClient.invalidateQueries({ queryKey: ["userProfile"] });
      } catch (error) {
        console.error("Failed to fetch user info during signup:", error);
      }
    },
    onError: (error: any) => {
      console.error("Signup failed:", error);
    },
  });
}

export function useSignupFlow() {
  const [state, setState] = useState({
    step: 1,
    terms: {
      service: false,
      privacy: false,
      marketing: false
    },
    email: "",
    verificationCode: "",
    password: "",
    passwordConfirm: ""
  });

  const [timerValue, setTimerValue] = useState(180);

  const sendVerificationMutation = useSendVerificationCode();
  const verifyEmailMutation = useVerifyEmail();
  const signupMutation = useSignup();

  useEffect(() => {
    if (state.step !== 3) return undefined;
    if (timerValue <= 0) return undefined;

    const intervalId = window.setInterval(() => {
      setTimerValue(prev => (prev <= 1 ? 0 : prev - 1));
    }, 1000);

    return () => window.clearInterval(intervalId);
  }, [state.step, timerValue]);

  const timer = useMemo(() => {
    const minutes = Math.floor(timerValue / 60);
    const seconds = timerValue % 60;
    return `${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`;
  }, [timerValue]);

  const updateField = (field: "email" | "verificationCode" | "password" | "passwordConfirm", value: string) => {
    setState(prev => ({ ...prev, [field]: value }));
  };

  const handleTermChange = (key: "service" | "privacy" | "marketing") => {
    setState(prev => ({
      ...prev,
      terms: { ...prev.terms, [key]: !prev.terms[key] }
    }));
  };

  const handleAllTermsChange = (checked: boolean) => {
    setState(prev => ({
      ...prev,
      terms: {
        service: checked,
        privacy: checked,
        marketing: checked
      }
    }));
  };

  const nextStep = () => {
    setState(prev => ({ ...prev, step: Math.min(prev.step + 1, 4) }));
  };

  const handleEmailSubmit = async () => {
    if (!state.email) return;
    try {
      await sendVerificationMutation.mutateAsync(state.email);
      setTimerValue(180);
      setState(prev => ({ ...prev, step: 3 }));
    } catch (error) {
      console.error("Send verification code failed:", error);
    }
  };

  const handleCodeSubmit = async () => {
    if (!state.email || !state.verificationCode) return;
    try {
      await verifyEmailMutation.mutateAsync({ email: state.email, code: state.verificationCode });
      setState(prev => ({ ...prev, step: 4 }));
    } catch (error) {
      console.error("Email verification failed:", error);
    }
  };

  const handlePasswordSubmit = async () => {
    if (!state.email || !state.password || state.password !== state.passwordConfirm) return;
    await signupMutation.mutateAsync({
      email: state.email,
      password: state.password,
      verificationCode: state.verificationCode,
      terms: {
        service: state.terms.service,
        privacy: state.terms.privacy,
        marketing: state.terms.marketing
      }
    });
  };

  return {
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
    isLoading: sendVerificationMutation.isPending || verifyEmailMutation.isPending || signupMutation.isPending,
    isSuccess: signupMutation.isSuccess
  };
}
