import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { E2eModule } from './e2e-config';

interface E2ePostgres {
  readonly containerId: string;
  readonly username: string;
  readonly databaseName: string;
}

export class CloudDatabase {
  constructor(private readonly module: E2eModule) {}

  run(sql: string): string {
    const { containerId, username, databaseName } = this.postgres();
    const psql = ['psql', '-v', 'ON_ERROR_STOP=1', '-qtA', '-U', username, '-d', databaseName];
    const answer = execFileSync('docker', ['exec', '-i', containerId, ...psql], {
      input: sql,
      encoding: 'utf-8',
    });
    return answer.trim();
  }

  private postgres(): E2ePostgres {
    const file = resolve(`../home-app-${this.module}/target/e2e-postgres/postgres.json`);
    return JSON.parse(readFileSync(file, 'utf-8')) as E2ePostgres;
  }
}
