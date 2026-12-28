"use client";

import { useState } from "react";
import { AccountForm } from "./account-form";
import { EmailField, PasswordField } from "./fields";
import { send } from "./send";

const MIN_PASSWORD_LENGTH = 15;

export function SignUpForm({ onCreated }: { onCreated: () => void }) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");

  const create = () =>
    send(
      "/api/auth/setup",
      // The streak needs the time zone, to know when your day ends
      { email, password, timezone: Intl.DateTimeFormat().resolvedOptions().timeZone },
      "Athena did not answer. Your account was not created. Check that it is running, then try again.",
    );

  return (
    <AccountForm label="Create account" sendingLabel="Creating account" onSend={create} onDone={onCreated}>
      <EmailField value={email} onChange={setEmail} />
      <PasswordField
        value={password}
        onChange={setPassword}
        autoComplete="new-password"
        minLength={MIN_PASSWORD_LENGTH}
        help={passwordHelp(password.length)}
      />
    </AccountForm>
  );
}

function passwordHelp(length: number): string {
  const missing = MIN_PASSWORD_LENGTH - length;
  if (length === 0) return `At least ${MIN_PASSWORD_LENGTH} characters. A short sentence works well.`;
  if (missing > 0) return `${missing} more ${missing === 1 ? "character" : "characters"}`;
  return "Long enough";
}
