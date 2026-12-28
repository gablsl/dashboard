import { expect, test } from "@playwright/test";

const password = "correct horse battery";

// In order, because the sign-up can happen only once
test.describe.configure({ mode: "serial" });

test("a new installation asks for an account and refuses a short password", async ({ page }) => {
  await page.goto("/");
  await expect(page).toHaveURL("/setup");

  await page.getByLabel("Email").fill("owner@example.com");
  await page.getByLabel("Password", { exact: true }).fill("too short");
  await page.getByRole("button", { name: "Create account" }).click();

  await expect(page.getByText("6 more characters")).toBeVisible();
  await expect(page).toHaveURL("/setup");
});

test("creates the account with the keyboard only", async ({ page }) => {
  await page.goto("/setup");
  await page.getByLabel("Email").focus();
  await page.keyboard.type("owner@example.com");
  await page.keyboard.press("Tab");
  await page.keyboard.type(password);
  await page.keyboard.press("Enter");

  await expect(page).toHaveURL("/");
  await expect(page.getByText("API online")).toBeVisible();
});

test("the sign-up is closed after the first account", async ({ page, request }) => {
  await page.goto("/setup");
  await expect(page).toHaveURL("/");

  const second = await request.post("/api/auth/setup", {
    data: { email: "second@example.com", password, timezone: "UTC" },
  });
  expect(second.status()).toBe(409);
});

test("shows offline when the API cannot be reached", async ({ page }) => {
  await page.route("**/api/health", (route) => route.fulfill({ status: 502 }));
  await page.goto("/");
  await expect(page.getByText("API offline")).toBeVisible();
});
