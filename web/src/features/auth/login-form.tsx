"use client";

import { useState } from "react";
import { AccountForm } from "./account-form";
import { EmailField, PasswordField } from "./fields";
import { send } from "./send";

export function LoginForm({ onLoggedIn }: { onLoggedIn: () => void }) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");

  const login = () =>
    send("/api/auth/login", { email, password }, "Athena did not answer. Check that it is running, then try again.");

  return (
    <AccountForm label="Log in" sendingLabel="Logging in" onSend={login} onDone={onLoggedIn}>
      <EmailField value={email} onChange={setEmail} />
      <PasswordField value={password} onChange={setPassword} autoComplete="current-password" />
    </AccountForm>
  );
}
