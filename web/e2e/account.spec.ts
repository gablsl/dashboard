import { expect, test, type Page } from "@playwright/test";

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

  await expect(page).toHaveURL("/login");
});

test("the sign-up is closed after the first account", async ({ page, request }) => {
  await page.goto("/setup");
  await expect(page).toHaveURL("/login");

  const second = await request.post("/api/auth/setup", {
    data: { email: "second@example.com", password, timezone: "UTC" },
  });
  expect(second.status()).toBe(409);
});

test("without a session, the home page and the data are closed", async ({ page, request }) => {
  await page.goto("/");
  await expect(page).toHaveURL("/login");
  expect((await request.get("/api/study/blocks")).status()).toBe(401);
});

test("a wrong password shows why and stays on the page", async ({ page }) => {
  await login(page, "wrong horse battery");
  await expect(page.getByText("Wrong email or password")).toBeVisible();
  await expect(page).toHaveURL("/login");
});

test("logs in, reloads and logs out", async ({ page, context }) => {
  await login(page, password);
  await expect(page).toHaveURL("/");
  await expect(page.getByText("API online")).toBeVisible();

  const cookie = (await context.cookies()).find((c) => c.name === "athena_access");
  expect(cookie).toMatchObject({ httpOnly: true, secure: true, sameSite: "Lax" });
  expect(await page.evaluate(() => document.cookie)).toBe("");

  await page.reload();
  await expect(page).toHaveURL("/");
  expect(await page.evaluate(async () => (await fetch("/api/study/blocks")).status)).toBe(200);

  await page.getByRole("button", { name: "Log out" }).click();
  await expect(page).toHaveURL("/login");
  expect(await page.evaluate(async () => (await fetch("/api/study/blocks")).status)).toBe(401);
  await page.goto("/");
  await expect(page).toHaveURL("/login");
});

test("shows offline when the API cannot be reached", async ({ page }) => {
  await login(page, password);
  await expect(page).toHaveURL("/");
  await page.route("**/api/health", (route) => route.fulfill({ status: 502 }));
  await page.goto("/");
  await expect(page.getByText("API offline")).toBeVisible();
});

async function login(page: Page, typedPassword: string) {
  await page.goto("/login");
  await page.getByLabel("Email").fill("owner@example.com");
  await page.getByLabel("Password", { exact: true }).fill(typedPassword);
  await page.getByRole("button", { name: "Log in" }).click();
}
