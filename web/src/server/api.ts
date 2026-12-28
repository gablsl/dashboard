/** The address of the Spring API. Read on each call, so one Docker image works anywhere. */
export function apiUrl(): string {
  return process.env.API_URL ?? "http://127.0.0.1:8080";
}

/** Is the sign-up still open? Returns null when the API does not answer. */
export async function readSetupOpen(): Promise<boolean | null> {
  try {
    const response = await fetch(new URL("/api/auth/setup", apiUrl()), {
      cache: "no-store",
      signal: AbortSignal.timeout(2_000),
    });
    if (!response.ok) return null;
    const body: { open: boolean } = await response.json();
    return body.open;
  } catch {
    return null;
  }
}
