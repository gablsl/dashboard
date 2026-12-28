import { expect, test } from "@playwright/test";

test("shows the real API as online", async ({ page }) => {
  await page.goto("/");
  await expect(page.getByText("API online")).toBeVisible();
});

test("shows offline when the API cannot be reached", async ({ page }) => {
  await page.route("**/api/health", (route) => route.fulfill({ status: 502 }));
  await page.goto("/");
  await expect(page.getByText("API offline")).toBeVisible();
});
