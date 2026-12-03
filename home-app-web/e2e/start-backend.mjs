import { spawn } from 'node:child_process';
import { join, resolve } from 'node:path';
import { startLookupStub } from './lookup-stub.mjs';

const port = process.argv[2] ?? '8090';
const data = resolve('../home-app-books/target/e2e');
const javaHome = process.env.JAVA_HOME;
const java = javaHome ? join(javaHome, 'bin', 'java') : 'java';
const stubPort = Number(port) + 1;
const stub = startLookupStub(stubPort);
const stubUrl = `http://localhost:${stubPort}`;

const backend = spawn(
  java,
  [
    '-jar',
    resolve('../home-app-books/target/home-app-books-1.0-exec.jar'),
    `--server.port=${port}`,
    '--spring.datasource.url=jdbc:h2:mem:e2e;MODE=PostgreSQL;DB_CLOSE_DELAY=-1',
    '--spring.datasource.username=sa',
    '--spring.datasource.password=',
    '--books.covers.storage=local',
    `--books.covers.directory=${data}/covers`,
    `--books.backup.directory=${data}/backup`,
    `--logging.file.name=${data}/books.log`,
    `--books.lookup.national-library-url=${stubUrl}/bn`,
    `--books.lookup.library-of-congress-url=${stubUrl}/loc`,
    `--books.lookup.e-isbn-url=${stubUrl}/eisbn`,
    `--books.lookup.open-library-url=${stubUrl}/openlibrary`,
    `--books.lookup.open-library-covers-url=${stubUrl}/covers`,
    `--books.lookup.wikidata-url=${stubUrl}/wikidata`,
    `--books.lookup.internet-archive-url=${stubUrl}/ia`,
    '--books.lookup.gap-between-calls=0s',
    '--books.lookup.allow-local-links=true',
  ],
  { stdio: 'inherit', env: { ...process.env, LOCALAPPDATA: data } },
);

const stop = () => {
  stub.close();
  backend.kill();
};
process.on('SIGINT', stop);
process.on('SIGTERM', stop);
backend.on('exit', (code) => process.exit(code ?? 0));
