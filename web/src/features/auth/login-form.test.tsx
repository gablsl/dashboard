// @vitest-environment jsdom
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, it, vi } from "vitest";
import { LoginForm } from "./login-form";

afterEach(cleanup);

async function fillAndSend() {
  await userEvent.type(screen.getByLabelText("Email"), "owner@example.com");
  await userEvent.type(screen.getByLabelText("Password"), "correct horse battery");
  await userEvent.click(screen.getByRole("button", { name: "Log in" }));
}

it("sends the email and password, then continues", async () => {
  const fetchMock = vi.fn(async () => new Response(null, { status: 204 }));
  vi.stubGlobal("fetch", fetchMock);
  const onLoggedIn = vi.fn();
  render(<LoginForm onLoggedIn={onLoggedIn} />);

  await fillAndSend();

  expect(onLoggedIn).toHaveBeenCalledOnce();
  const [url, options] = fetchMock.mock.calls[0] as unknown as [string, RequestInit];
  expect(url).toBe("/api/auth/login");
  expect(JSON.parse(options.body as string)).toEqual({ email: "owner@example.com", password: "correct horse battery" });
});

it("shows the reason and keeps the email", async () => {
  vi.stubGlobal("fetch", vi.fn(async () => Response.json({ detail: "Wrong email or password" }, { status: 401 })));
  const onLoggedIn = vi.fn();
  render(<LoginForm onLoggedIn={onLoggedIn} />);

  await fillAndSend();

  expect((await screen.findByRole("alert")).textContent).toContain("Wrong email or password");
  expect((screen.getByLabelText("Email") as HTMLInputElement).value).toBe("owner@example.com");
  expect(onLoggedIn).not.toHaveBeenCalled();
});

it("says what to do when the API cannot be reached", async () => {
  vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new TypeError("failed")));
  render(<LoginForm onLoggedIn={vi.fn()} />);

  await fillAndSend();

  expect((await screen.findByRole("alert")).textContent).toContain("Athena did not answer");
});
