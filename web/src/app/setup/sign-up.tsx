"use client";

import { useRouter } from "next/navigation";
import { SignUpForm } from "@/features/auth/sign-up-form";

export function SignUp() {
  const router = useRouter();
  // Continues at the login. Typing the password once more also shows that it was saved correctly.
  return <SignUpForm onCreated={() => router.replace("/login")} />;
}
