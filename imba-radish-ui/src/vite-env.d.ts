/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** 系统名称（见 .env） */
  readonly VITE_APP_NAME?: string
}

declare module 'node-forge'
