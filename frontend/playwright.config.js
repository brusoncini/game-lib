import { defineConfig } from "@playwright/test";
export default defineConfig({
  testDir: "tests",
  use: {
    baseURL: "http://127.0.0.1:5179",
    channel: process.platform === "win32" ? "msedge" : undefined,
  },
  webServer: [
    {
      command:
        (process.platform === "win32" ? "gradlew.bat" : "./gradlew") +
        ' bootRun --args="--server.port=18089 --server.address=127.0.0.1 --spring.profiles.active=dev --spring.datasource.url=jdbc:h2:mem:frontend_test"',
      cwd: "../backend",
      url: "http://127.0.0.1:18089/v3/api-docs",
      timeout: 120000,
    },
    {
      command: "npm run dev -- --host 127.0.0.1 --port 5179 --strictPort",
      env: { API_URL: "http://127.0.0.1:18089" },
      url: "http://127.0.0.1:5179",
    },
  ],
});
