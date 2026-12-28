// @vitest-environment jsdom
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, it, vi } from "vitest";
import { ApiStatus } from "./api-status";

afterEach(cleanup);

it("shows online when the API answers UP", async () => {
  const fetchMock = vi.fn(async () => Response.json({ status: "UP" }));
  vi.stubGlobal("fetch", fetchMock);
  render(<ApiStatus />);
  expect(await screen.findByText("API online")).toBeDefined();
  expect(fetchMock).toHaveBeenCalledWith("/api/health", expect.anything());
});

it("shows offline when the proxy returns an error", async () => {
  vi.stubGlobal("fetch", vi.fn(async () => new Response(null, { status: 502 })));
  render(<ApiStatus />);
  expect(await screen.findByText("API offline")).toBeDefined();
});

it("shows offline when the request fails, and recovers with Check again", async () => {
  const fetchMock = vi.fn().mockRejectedValueOnce(new TypeError("failed"));
  fetchMock.mockResolvedValue(Response.json({ status: "UP" }));
  vi.stubGlobal("fetch", fetchMock);
  render(<ApiStatus />);
  await userEvent.click(await screen.findByRole("button", { name: "Check again" }));
  expect(await screen.findByText("API online")).toBeDefined();
});
