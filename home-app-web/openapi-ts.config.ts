import { defineConfig } from '@hey-api/openapi-ts';

function apiOf(module: string) {
  return {
    input: `../home-app-${module}/openapi/${module}-api.json`,
    output: {
      path: `projects/${module}/src/app/api/${module}`,
      postProcess: ['prettier' as const],
    },
    plugins: ['@hey-api/typescript' as const],
  };
}

export default defineConfig([
  apiOf('books'),
  apiOf('finance'),
  apiOf('organizer'),
  apiOf('sport'),
  apiOf('trips'),
]);
