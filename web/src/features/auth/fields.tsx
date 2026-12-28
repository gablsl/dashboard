"use client";

import { useState } from "react";
import styles from "./form.module.css";

type FieldProps = { value: string; onChange: (value: string) => void };

export function EmailField({ value, onChange }: FieldProps) {
  return (
    <div className={styles.field}>
      <label htmlFor="email">Email</label>
      <input
        id="email"
        name="email"
        type="email"
        // "username" tells the password manager to save it together with the password
        autoComplete="username"
        required
        maxLength={254}
        value={value}
        onChange={(event) => onChange(event.target.value)}
      />
    </div>
  );
}

type PasswordFieldProps = FieldProps & {
  autoComplete: "new-password" | "current-password";
  minLength?: number;
  help?: string;
};

export function PasswordField({ value, onChange, autoComplete, minLength, help }: PasswordFieldProps) {
  const [visible, setVisible] = useState(false);

  return (
    <div className={styles.field}>
      <label htmlFor="password">Password</label>
      <div className={styles.password}>
        <input
          id="password"
          name="password"
          type={visible ? "text" : "password"}
          autoComplete={autoComplete}
          required
          minLength={minLength}
          aria-describedby={help ? "password-help" : undefined}
          value={value}
          onChange={(event) => onChange(event.target.value)}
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
      {help && (
        <p id="password-help" className={styles.help}>
          {help}
        </p>
      )}
    </div>
  );
}
