import { apiUrl } from "@/server/api";

/**
 * Forwards /api/* to the Spring API, so the browser only talks to one origin.
 *
 * This is not a rewrite in next.config, because those are fixed at build time.
 * Here the address is read on each request, so one Docker image works anywhere.
 */
const TIMEOUT_MS = 10_000;

// These describe one network connection, so they must not travel to the next one
const HOP_BY_HOP = ["connection", "keep-alive", "te", "trailer", "transfer-encoding", "upgrade"];

// The browser must not choose these. Otherwise it could fake its IP address.
const UNTRUSTED = ["forwarded", "x-forwarded-for", "x-forwarded-host", "x-forwarded-port", "x-forwarded-proto", "x-real-ip"];

async function forward(request: Request): Promise<Response> {
  const incoming = new URL(request.url);
  const target = new URL(apiUrl());
  // Only path and query come from the request, so it can never change the host
  target.pathname = incoming.pathname;
  target.search = incoming.search;

  const headers = without(request.headers, [...HOP_BY_HOP, ...UNTRUSTED, "host", "content-length"]);

  try {
    const response = await fetch(target, {
      method: request.method,
      headers,
      body: request.body,
      // Node needs this to send a body as a stream
      duplex: "half",
      redirect: "manual",
      cache: "no-store",
      signal: AbortSignal.any([request.signal, AbortSignal.timeout(TIMEOUT_MS)]),
    } as RequestInit);

    return new Response(response.body, {
      status: response.status,
      // fetch already decompressed the body, so these two would be wrong
      headers: without(response.headers, [...HOP_BY_HOP, "content-encoding", "content-length"]),
    });
  } catch (error) {
    // The details go to the server log. The browser only learns that the API is unreachable.
    console.error("API request failed", { method: request.method, path: incoming.pathname, error });
    return Response.json(
      { type: "about:blank", title: "The API is not available", status: 502 },
      { status: 502, headers: { "content-type": "application/problem+json", "cache-control": "no-store" } },
    );
  }
}

function without(source: Headers, names: string[]): Headers {
  const headers = new Headers(source);
  for (const name of names) headers.delete(name);
  return headers;
}

export {
  forward as GET,
  forward as HEAD,
  forward as POST,
  forward as PUT,
  forward as PATCH,
  forward as DELETE,
};
