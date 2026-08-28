/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string
  readonly VITE_WS_BASE_URL?: string
  readonly VITE_ENABLE_MOCK_SCAN?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
