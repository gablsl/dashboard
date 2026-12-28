"use client";

import { useRouter } from "next/navigation";
import { SignUpForm } from "@/features/auth/sign-up-form";

export function SignUp() {
  const router = useRouter();
  return <SignUpForm onCreated={() => router.replace("/")} />;
}
