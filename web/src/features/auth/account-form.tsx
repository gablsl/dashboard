"use client";

import { useState, type FormEvent, type ReactNode } from "react";
import styles from "./form.module.css";

type Props = {
  label: string;
  sendingLabel: string;
  /** Returns null when it worked, or the reason why it did not. */
  onSend: () => Promise<string | null>;
  onDone: () => void;
  children: ReactNode;
};

/** What the sign-up and the login have in common: one send at a time, and a visible error. */
export function AccountForm({ label, sendingLabel, onSend, onDone, children }: Props) {
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (sending) return;
    setSending(true);
    setError(null);
    const reason = await onSend();
    if (reason === null) {
      onDone();
    } else {
      setError(reason);
      setSending(false);
    }
  }

  return (
    // method="post" matters if JavaScript fails: a GET form would put the password in the address bar
    <form className={styles.form} method="post" onSubmit={submit}>
      {children}
      {error && (
        <p className={styles.error} role="alert">
          {error}
        </p>
      )}
      <button type="submit" className={styles.submit} aria-disabled={sending}>
        {sending ? sendingLabel : label}
      </button>
    </form>
  );
}
