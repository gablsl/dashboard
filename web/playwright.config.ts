import { defineConfig } from "@playwright/test";

// Start these tests with "npm run e2e". It creates a separate Athena with an empty database,
// because the tests create an account. They must never run on your real one (port 3000).
export default defineConfig({
  testDir: "e2e",
  workers: 1,
  forbidOnly: !!process.env.CI,
  use: { baseURL: "http://localhost:3100", trace: "retain-on-failure" },
});
