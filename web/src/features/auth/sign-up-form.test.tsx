// @vitest-environment jsdom
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, it, vi } from "vitest";
import { SignUpForm } from "./sign-up-form";

afterEach(cleanup);

async function fillAndSend() {
  await userEvent.type(screen.getByLabelText("Email"), "owner@example.com");
  await userEvent.type(screen.getByLabelText("Password"), "correct horse battery");
  await userEvent.click(screen.getByRole("button", { name: "Create account" }));
}

it("sends the account with the time zone, then continues", async () => {
  const fetchMock = vi.fn(async () => new Response(null, { status: 201 }));
  vi.stubGlobal("fetch", fetchMock);
  const onCreated = vi.fn();
  render(<SignUpForm onCreated={onCreated} />);

  await fillAndSend();

  expect(onCreated).toHaveBeenCalledOnce();
  const [url, options] = fetchMock.mock.calls[0] as unknown as [string, RequestInit];
  expect(url).toBe("/api/auth/setup");
  expect(JSON.parse(options.body as string)).toEqual({
    email: "owner@example.com",
    password: "correct horse battery",
    timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
  });
});

it("shows the reason from the API and keeps what was typed", async () => {
  vi.stubGlobal("fetch", vi.fn(async () => Response.json({ detail: "Athena already has an account" }, { status: 409 })));
  const onCreated = vi.fn();
  render(<SignUpForm onCreated={onCreated} />);

  await fillAndSend();

  expect((await screen.findByRole("alert")).textContent).toContain("Athena already has an account");
  expect((screen.getByLabelText("Email") as HTMLInputElement).value).toBe("owner@example.com");
  expect(onCreated).not.toHaveBeenCalled();
});

it("says what to do when the API cannot be reached", async () => {
  vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new TypeError("failed")));
  render(<SignUpForm onCreated={vi.fn()} />);

  await fillAndSend();

  expect((await screen.findByRole("alert")).textContent).toContain("Your account was not created");
});

it("can show and hide the password", async () => {
  render(<SignUpForm onCreated={vi.fn()} />);
  const input = screen.getByLabelText("Password") as HTMLInputElement;
  expect(input.type).toBe("password");

  await userEvent.click(screen.getByRole("button", { name: "Show password" }));

  expect(input.type).toBe("text");
  expect(screen.getByRole("button", { name: "Hide password" })).toBeDefined();
});
