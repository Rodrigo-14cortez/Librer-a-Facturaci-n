import { defineConfig } from 'vite';

const local = {
    host: 'localhost',
    port: 5173,
    strictPort: true,
    proxy: {
        '/api': {
            target: 'http://127.0.0.1:9080',
            changeOrigin: false,
            xfwd: false
        }
    }
};

export default defineConfig({ server: local, preview: local });
