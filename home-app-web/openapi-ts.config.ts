import { defineConfig } from '@hey-api/openapi-ts';

export default defineConfig({
  input: '../home-app-books/openapi/books-api.json',
  output: { path: 'projects/books/src/app/api/books', postProcess: ['prettier'] },
  plugins: ['@hey-api/typescript'],
});
