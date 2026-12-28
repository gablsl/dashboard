import { cookies } from "next/headers";
import { redirect } from "next/navigation";

/** The address of the Spring API. Read on each call, so one Docker image works anywhere. */
export function apiUrl(): string {
  return process.env.API_URL ?? "http://127.0.0.1:8080";
}

type Visitor = "new-installation" | "logged-out" | "logged-in" | "api-offline";

async function get(path: string): Promise<Response> {
  return fetch(new URL(path, apiUrl()), {
    headers: { cookie: (await cookies()).toString() },
    cache: "no-store",
    signal: AbortSignal.timeout(2_000),
  });
}

async function readVisitor(): Promise<Visitor> {
  try {
    const [me, setup] = await Promise.all([get("/api/auth/me"), get("/api/auth/setup")]);
    if (me.ok) return "logged-in";
    if (me.status !== 401 || !setup.ok) return "api-offline";
    const { open }: { open: boolean } = await setup.json();
    return open ? "new-installation" : "logged-out";
  } catch {
    return "api-offline";
  }
}

const HOME: Record<Visitor, string> = {
  "new-installation": "/setup",
  "logged-out": "/login",
  "logged-in": "/",
  // The home page explains how to start the API
  "api-offline": "/",
};

/**
 * Sends the visitor to the right page. This only chooses the screen.
 * The real protection is in the API, which gives no data without a session.
 */
export async function requirePage(page: "/setup" | "/login" | "/"): Promise<Visitor> {
  const visitor = await readVisitor();
  if (HOME[visitor] !== page) redirect(HOME[visitor]);
  return visitor;
}
