import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

const local = {
  host: '127.0.0.1',
  strictPort: true,
  cors: false,
  proxy: { '/api/v1/': process.env.BRIDGE_API || 'http://127.0.0.1:8080' },
};

export default defineConfig({
  plugins: [react()],
  server: { ...local, port: 5174 },
  preview: { ...local, port: 4173 },
});
