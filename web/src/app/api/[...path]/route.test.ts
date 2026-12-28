import { createServer, type IncomingMessage, type Server, type ServerResponse } from "node:http";
import type { AddressInfo } from "node:net";
import { afterEach, describe, expect, it, vi } from "vitest";
import { GET, POST } from "./route";

let server: Server | undefined;

/** Starts a real HTTP server that plays the role of the Spring API. */
async function startApi(handler: (req: IncomingMessage, res: ServerResponse) => void) {
  const api = createServer(handler);
  server = api;
  await new Promise<void>((resolve) => api.listen(0, "127.0.0.1", resolve));
  const url = `http://127.0.0.1:${(api.address() as AddressInfo).port}`;
  vi.stubEnv("API_URL", url);
  return url;
}

function stopApi() {
  server?.closeAllConnections();
  return new Promise<void>((resolve) => (server ? server.close(() => resolve()) : resolve()));
}

afterEach(async () => {
  await stopApi();
  server = undefined;
});

describe("API proxy", () => {
  it("forwards the path, query and response", async () => {
    let seen: string | undefined;
    await startApi((req, res) => {
      seen = req.url;
      res.writeHead(200, { "content-type": "application/json" }).end('{"status":"UP"}');
    });

    const response = await GET(new Request("http://localhost:3000/api/health?a=1"));

    expect(seen).toBe("/api/health?a=1");
    expect(response.status).toBe(200);
    expect(await response.json()).toEqual({ status: "UP" });
  });

  it("forwards the method, body and cookies", async () => {
    let seen = {};
    await startApi((req, res) => {
      let body = "";
      req.on("data", (chunk) => (body += chunk));
      req.on("end", () => {
        seen = { method: req.method, body, cookie: req.headers.cookie };
        res.writeHead(201).end();
      });
    });

    const response = await POST(
      new Request("http://localhost:3000/api/blocks", {
        method: "POST",
        body: '{"a":1}',
        headers: { cookie: "session=abc" },
      }),
    );

    expect(response.status).toBe(201);
    expect(seen).toEqual({ method: "POST", body: '{"a":1}', cookie: "session=abc" });
  });

  it("keeps every cookie the API sets", async () => {
    await startApi((_, res) => res.writeHead(204, { "set-cookie": ["a=1; HttpOnly", "b=2"] }).end());

    const response = await GET(new Request("http://localhost:3000/api/x"));

    expect(response.status).toBe(204);
    expect(response.headers.getSetCookie()).toEqual(["a=1; HttpOnly", "b=2"]);
  });

  it("does not let the browser fake its IP address", async () => {
    let headers: IncomingMessage["headers"] = {};
    await startApi((req, res) => {
      headers = req.headers;
      res.end();
    });

    await GET(
      new Request("http://localhost:3000/api/x", {
        headers: { "x-forwarded-for": "1.2.3.4", forwarded: "for=1.2.3.4" },
      }),
    );

    expect(headers.host).toBeDefined(); // proves that the request arrived
    expect(headers["x-forwarded-for"]).toBeUndefined();
    expect(headers.forwarded).toBeUndefined();
  });

  it("returns redirects to the browser instead of following them", async () => {
    await startApi((_, res) => res.writeHead(302, { location: "http://evil.example/" }).end());

    const response = await GET(new Request("http://localhost:3000/api/x"));

    expect(response.status).toBe(302);
  });

  it("returns 502 without internal details when the API is down", async () => {
    vi.spyOn(console, "error").mockImplementation(() => {});
    const url = await startApi(() => {});
    await stopApi();

    const response = await GET(new Request("http://localhost:3000/api/health"));
    const body = await response.text();

    expect(response.status).toBe(502);
    expect(response.headers.get("content-type")).toBe("application/problem+json");
    expect(body).not.toContain(new URL(url).port);
  });
});
