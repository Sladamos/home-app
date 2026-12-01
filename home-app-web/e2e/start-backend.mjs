import { spawn } from 'node:child_process';
import { join, resolve } from 'node:path';

const port = process.argv[2] ?? '8090';
const data = resolve('../home-app-books/target/e2e');
const javaHome = process.env.JAVA_HOME;
const java = javaHome ? join(javaHome, 'bin', 'java') : 'java';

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
  ],
  { stdio: 'inherit' },
);

const stop = () => backend.kill();
process.on('SIGINT', stop);
process.on('SIGTERM', stop);
backend.on('exit', (code) => process.exit(code ?? 0));
