"use client";

import { useState } from "react";
import styles from "./form.module.css";
import { send } from "./send";

export function LogoutButton() {
  const [error, setError] = useState<string | null>(null);

  async function logout() {
    const reason = await send("/api/auth/logout", {}, "Athena did not answer. You are still logged in. Try again.");
    if (reason !== null) return setError(reason);
    // A full page load on purpose, so nothing from the session stays in memory
    // eslint-disable-next-line @next/next/no-location-assign-relative-destination
    window.location.assign("/login");
  }

  return (
    <div className={styles.field}>
      <button type="button" className={styles.quiet} onClick={logout}>
        Log out
      </button>
      {error && (
        <p className={styles.error} role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
