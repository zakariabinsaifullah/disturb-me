import { defineConfig } from "cf/config";

// Static site: `cf deploy ./public` uploads it as an assets-only Worker.
export default defineConfig({
  worker: {
    name: "disturbme-website",
    compatibilityDate: "2026-12-21",
    domains: ["disturbme.devzakaria.com"],
    assets: { htmlHandling: "auto-trailing-slash", notFoundHandling: "404-page" },
  },
});
