// @ts-check
const eslint = require('@eslint/js');
const { defineConfig } = require('eslint/config');
const tseslint = require('typescript-eslint');
const angular = require('angular-eslint');
const { readdirSync } = require('node:fs');
const { join } = require('node:path');

const MODULES = readdirSync(join(__dirname, 'projects')).filter((project) => project !== 'shell');

function bordersOf(project) {
  const others = MODULES.filter((module) => module !== project);
  const patterns = [];
  if (others.length > 0) {
    patterns.push({
      regex: `(^|/)(${others.join('|')})/(src|public)/`,
      message:
        'A HomeApp module uses only its own files and @home-app/shell, so it works without the others.',
    });
  }
  if (project !== 'shell') {
    patterns.push({
      regex: '(^|/)shell/src/',
      message: 'Use @home-app/shell instead of the files behind it.',
    });
  }
  return {
    files: [`projects/${project}/**/*.ts`],
    rules: { 'no-restricted-imports': ['error', { patterns }] },
  };
}

module.exports = defineConfig([
  { ignores: ['projects/*/src/app/api/**', 'dist/**'] },
  {
    files: ['**/*.ts'],
    extends: [
      eslint.configs.recommended,
      tseslint.configs.recommended,
      tseslint.configs.stylistic,
      angular.configs.tsRecommended,
    ],
    processor: angular.processInlineTemplates,
    rules: {
      '@angular-eslint/directive-selector': [
        'error',
        {
          type: 'attribute',
          prefix: 'app',
          style: 'camelCase',
        },
      ],
      '@angular-eslint/component-selector': [
        'error',
        {
          type: 'element',
          prefix: 'app',
          style: 'kebab-case',
        },
      ],
    },
  },
  ...[...MODULES, 'shell'].map(bordersOf),
  {
    files: ['**/*.html'],
    extends: [angular.configs.templateRecommended, angular.configs.templateAccessibility],
    rules: {},
  },
]);
