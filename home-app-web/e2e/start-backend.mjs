import { mkdirSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { inMemoryDatabase, postgresDatabase, startBackend } from './backend.mjs';
import { startLookupStub } from './lookup-stub.mjs';

const port = process.argv[2] ?? '8090';
const databaseKind = process.argv[3] ?? 'h2';
const module = process.argv[4] ?? 'books';
const dataFolder = resolve(`../home-app-${module}/target/e2e-${databaseKind}`);
const stubPort = Number(port) + 1;
const stub = startLookupStub(stubPort);
const onPostgres = databaseKind === 'postgres';
const database = onPostgres ? await postgresDatabase() : inMemoryDatabase();
if (onPostgres) {
  mkdirSync(dataFolder, { recursive: true });
  writeFileSync(
    join(dataFolder, 'postgres.json'),
    JSON.stringify({
      containerId: database.containerId,
      username: database.username,
      databaseName: database.databaseName,
    }),
  );
}
const backend = startBackend({
  module,
  port,
  database,
  dataFolder,
  lookupUrl: `http://localhost:${stubPort}`,
  scannerRelay: onPostgres,
});
const stop = async () => {
  stub.close();
  await backend.stop();
  await database.stop?.();
};
process.on('SIGINT', stop);
process.on('SIGTERM', stop);
const code = await backend.exited;
await database.stop?.();
process.exit(code);
