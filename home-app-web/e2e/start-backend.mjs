import { resolve } from 'node:path';
import { inMemoryDatabase, postgresDatabase, startBackend } from './backend.mjs';
import { startLookupStub } from './lookup-stub.mjs';

const port = process.argv[2] ?? '8090';
const databaseKind = process.argv[3] ?? 'h2';
const dataFolder = resolve(`../home-app-books/target/e2e-${databaseKind}`);
const stubPort = Number(port) + 1;
const stub = startLookupStub(stubPort);
const database = databaseKind === 'postgres' ? await postgresDatabase() : inMemoryDatabase();
const backend = startBackend({
  port,
  database,
  dataFolder,
  lookupUrl: `http://localhost:${stubPort}`,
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
