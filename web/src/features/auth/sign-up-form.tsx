"use client";

import { useState, type FormEvent } from "react";
import styles from "./sign-up-form.module.css";

const MIN_PASSWORD_LENGTH = 15;

const UNREACHABLE = "Athena did not answer. Your account was not created. Check that it is running, then try again.";

/** Returns null when the account was created, or the reason why it was not. */
async function createAccount(email: string, password: string): Promise<string | null> {
  try {
    const response = await fetch("/api/auth/setup", {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({
        email,
        password,
        // The streak needs to know when your day ends
        timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
      }),
    });
    if (response.ok) return null;
    if (response.status >= 500) return UNREACHABLE;
    const problem: { detail?: string } = await response.json();
    return problem.detail ?? UNREACHABLE;
  } catch {
    return UNREACHABLE;
  }
}

export function SignUpForm({ onCreated }: { onCreated: () => void }) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [visible, setVisible] = useState(false);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const missing = MIN_PASSWORD_LENGTH - password.length;

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (sending) return;
    setSending(true);
    setError(null);
    const reason = await createAccount(email, password);
    if (reason === null) {
      onCreated();
    } else {
      setError(reason);
      setSending(false);
    }
  }

  return (
    // method="post" matters if JavaScript fails: a GET form would put the password in the address bar
    <form className={styles.form} method="post" onSubmit={submit}>
      <div className={styles.field}>
        <label htmlFor="email">Email</label>
        <input
          id="email"
          name="email"
          type="email"
          autoComplete="username"
          required
          maxLength={254}
          value={email}
          onChange={(event) => setEmail(event.target.value)}
        />
      </div>

      <div className={styles.field}>
        <label htmlFor="password">Password</label>
        <div className={styles.password}>
          <input
            id="password"
            name="password"
            type={visible ? "text" : "password"}
            autoComplete="new-password"
            required
            minLength={MIN_PASSWORD_LENGTH}
            aria-describedby="password-help"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
          />
          <button
            type="button"
            className={styles.toggle}
            aria-label={visible ? "Hide password" : "Show password"}
            onClick={() => setVisible(!visible)}
          >
            {visible ? "Hide" : "Show"}
          </button>
        </div>
        <p id="password-help" className={styles.help}>
          {password.length === 0 && `At least ${MIN_PASSWORD_LENGTH} characters. A short sentence works well.`}
          {password.length > 0 && missing > 0 && `${missing} more ${missing === 1 ? "character" : "characters"}`}
          {missing <= 0 && "Long enough"}
        </p>
      </div>

      {error && (
        <p className={styles.error} role="alert">
          {error}
        </p>
      )}

      <button type="submit" className={styles.submit} aria-disabled={sending}>
        {sending ? "Creating account" : "Create account"}
      </button>
    </form>
  );
}
