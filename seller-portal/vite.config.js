import { defineConfig } from 'vitest/config'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
    plugins: [vue()],
    server: {
        port: 5173,
        proxy: {
            '/modeles': 'http://localhost:8080',
            '/statistiques': 'http://localhost:8081'
        }
    },
    test: {
        environment: 'jsdom'
    }
})