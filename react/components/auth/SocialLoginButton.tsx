import React from "react";
import { SocialProvider } from "./authDesignTokens";

interface SocialLoginButtonProps {
  provider: SocialProvider;
  onClick: (provider: SocialProvider) => void;
}

const providerLabels: Record<SocialProvider, string> = {
  google: "구글 로그인",
  naver: "네이버 로그인",
  kakao: "카카오 로그인",
  apple: "애플 로그인",
};

export function SocialLoginButton({
  provider,
  onClick,
}: SocialLoginButtonProps): React.ReactElement {
  return (
    <button
      type="button"
      aria-label={providerLabels[provider]}
      data-testid={`social-login-${provider}`}
      data-provider={provider}
      onClick={() => onClick(provider)}
      className="flex h-[3.375rem] w-[3.375rem] shrink-0 items-center justify-center overflow-hidden rounded-full"
    >
      <img
        src={`/assets/auth/social-${provider}.svg`}
        alt=""
        aria-hidden="true"
        className="h-full w-full"
      />
    </button>
  );
}
