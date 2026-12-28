import { defineConfig } from "@playwright/test";

// Runs against the real stack. Start it first with: docker compose up
export default defineConfig({
  testDir: "e2e",
  forbidOnly: !!process.env.CI,
  use: { baseURL: "http://localhost:3000", trace: "retain-on-failure" },
});
