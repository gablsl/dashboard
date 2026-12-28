"use client";

import { useRouter } from "next/navigation";
import { LoginForm } from "@/features/auth/login-form";

export function Login() {
  const router = useRouter();
  return <LoginForm onLoggedIn={() => router.replace("/")} />;
}
