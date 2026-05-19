import type React from "react";

export type SocialProvider = "google" | "naver" | "kakao" | "apple";

export interface AgreementItem {
  id: string;
  label: string;
  checked: boolean;
  required?: boolean;
  detail?: React.ReactNode;
}

export interface AuthPrimaryButtonProps
  extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  tone?: "primary" | "disabled";
}

export const authLayout = {
  shell:
    "min-h-screen w-full bg-[#f8fafc] px-[1.25rem] py-[1.5rem] text-[#121926]",
  container: "mx-auto flex w-full max-w-[20rem] flex-col md:max-w-[25rem]",
  panel: "w-full max-w-[20rem] md:max-w-[25rem]",
  shadow: "shadow-[0_1px_2px_0_rgba(16,24,40,0.05)]",
};

export const socialProviders: Array<SocialProvider> = [
  "google",
  "naver",
  "kakao",
  "apple",
];
