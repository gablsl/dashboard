"use client";

import { useCallback, useEffect, useState } from "react";
import styles from "./api-status.module.css";

type Status = "checking" | "online" | "offline";

const CHECK_EVERY_MS = 10_000;

const LABELS: Record<Status, string> = {
  checking: "Checking the API",
  online: "API online",
  offline: "API offline",
};

async function readStatus(): Promise<Status> {
  try {
    const response = await fetch("/api/health", { cache: "no-store" });
    if (!response.ok) return "offline";
    const body: { status?: string } = await response.json();
    return body.status === "UP" ? "online" : "offline";
  } catch {
    return "offline";
  }
}

export function ApiStatus() {
  const [status, setStatus] = useState<Status>("checking");

  const check = useCallback(async () => setStatus(await readStatus()), []);

  useEffect(() => {
    let active = true;
    const run = async () => {
      const next = await readStatus();
      if (active) setStatus(next);
    };
    void run();
    const timer = setInterval(run, CHECK_EVERY_MS);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, []);

  return (
    <section className={styles.status} data-status={status}>
      {/* role="status" makes screen readers announce changes */}
      <p className={styles.label} role="status">
        <span className={styles.mark} aria-hidden="true" />
        <span>{LABELS[status]}</span>
      </p>
      {status === "offline" && (
        <>
          <p className={styles.help}>
            Start it with <code>docker compose up</code>. This page checks again every 10 seconds.
          </p>
          <button className={styles.button} type="button" onClick={check}>
            Check again
          </button>
        </>
      )}
    </section>
  );
}
