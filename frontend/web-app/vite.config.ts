// [IMPORT] defineConfig: a helper that gives TypeScript autocompletion for Vite's options.
import { defineConfig } from 'vitest/config'
/// <reference types="vitest/config" />
// [IMPORT] The official React plugin: JSX transform + Fast Refresh (React-aware HMR).
import react from '@vitejs/plugin-react'

// [EXPORT] Vite loads the default export of this file as its configuration.
export default defineConfig({
  // [OPTION] Plugins that extend Vite. This line came with the template.
  plugins: [react()],

  // [OPTION] NEW: settings for Vitest. Vitest reuses everything else in this file (plugins, aliases...).
  test: {
    // [OPTION] Run tests in the simulated browser (jsdom) instead of plain Node.
    environment: 'jsdom',
    // [OPTION] A file that runs before every test file: matchers, the fake server, cleanup.
    setupFiles: ['./src/test/setup.ts'],
  },

  // [OPTION] Settings for the dev server ("npm run dev"). They don't affect "npm run build".
  server: {
    // [OPTION] Always use port 5173...
    port: 5173,
    // [OPTION] ...and fail loudly if it's taken, instead of silently switching to 5174.
    strictPort: true,

    // [OPTION] Proxy rules: "path prefix" -> where to forward it.
    proxy: {
      // [RULE] Every request starting with /api goes to the gateway. [BG-PROXY 1]
      '/api': {
        // [OPTION] The gateway's address. The path is kept: /api/auth/login -> http://localhost:8088/api/auth/login
        target: 'http://localhost:8088',
        // [OPTION] Rewrites the Host header to localhost:8088, so the gateway sees a "normal" request to itself.
        changeOrigin: true,
      },
      // [RULE] NEW: WebSocket connections to /ws go to the notification service.
      '/ws': {
        target: 'http://localhost:8084',
        // [OPTION] ws: true = also forward WebSocket upgrade requests (not only plain HTTP).
        ws: true,
        changeOrigin: true,
      },
    },
  },
})
