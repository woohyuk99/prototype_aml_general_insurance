import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';

// 개발할 때 /api 요청을 백엔드로 넘긴다. 주소가 같아 보여서 CORS 설정이 필요 없다.
export default defineConfig({
  plugins: [react()],
  server: { proxy: { '/api': process.env.API_URL ?? 'http://localhost:8080' } },
});
