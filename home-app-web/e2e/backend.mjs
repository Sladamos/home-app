import { spawn } from 'node:child_process';
import { join, resolve } from 'node:path';
import { PostgreSqlContainer } from '@testcontainers/postgresql';

const POSTGRES_IMAGE = 'postgres:17-alpine';
const HEALTH_TRIES = 240;
const HEALTH_PAUSE_MS = 500;

export function inMemoryDatabase() {
  return { url: 'jdbc:h2:mem:e2e;MODE=PostgreSQL;DB_CLOSE_DELAY=-1', username: 'sa', password: '' };
}

export function fileDatabase(folder) {
  return { url: `jdbc:h2:file:${folder}/library;MODE=PostgreSQL`, username: 'sa', password: '' };
}

export async function postgresDatabase() {
  const container = await new PostgreSqlContainer(POSTGRES_IMAGE).start();
  return {
    url: `jdbc:postgresql://${container.getHost()}:${container.getPort()}/${container.getDatabase()}`,
    username: container.getUsername(),
    password: container.getPassword(),
    driver: 'org.postgresql.Driver',
    containerId: container.getId(),
    databaseName: container.getDatabase(),
    stop: () => container.stop(),
  };
}

const guestUrlTemplate = 'jdbc:postgresql://{host}:{port}/{database}';

export function startBackend({
  module = 'books',
  port,
  database,
  dataFolder,
  clockOffset = '0s',
  lookupUrl,
  scannerRelay,
}) {
  const backendJar = resolve(`../home-app-${module}/target/home-app-${module}-1.0-exec.jar`);
  const javaHome = process.env.JAVA_HOME;
  const java = javaHome ? join(javaHome, 'bin', 'java') : 'java';
  const backend = spawn(
    java,
    [
      '-jar',
      backendJar,
      `--server.port=${port}`,
      `--spring.datasource.url=${database.url}`,
      `--spring.datasource.username=${database.username}`,
      `--spring.datasource.password=${database.password}`,
      ...(database.driver ? [`--spring.datasource.driver-class-name=${database.driver}`] : []),
      `--books.clock.offset=${clockOffset}`,
      '--management.endpoints.web.exposure.include=health,shutdown',
      '--management.endpoint.shutdown.access=unrestricted',
      '--books.covers.storage=local',
      `--books.covers.directory=${dataFolder}/covers`,
      `--books.backup.directory=${dataFolder}/backup`,
      `--finance.backup.directory=${dataFolder}/backup`,
      `--organizer.backup.directory=${dataFolder}/backup`,
      '--organizer.reminders.cron=-',
      `--sport.backup.directory=${dataFolder}/backup`,
      '--sport.backup.cron=-',
      '--sport.files.storage=local',
      `--sport.files.directory=${dataFolder}/sport`,
      `--trips.backup.directory=${dataFolder}/backup`,
      '--trips.backup.cron=-',
      '--trips.people.cron=-',
      ...(database.driver ? [`--home-app.guests.url-template=${guestUrlTemplate}`] : []),
      `--home-app.organizer.manuals.directory=${dataFolder}/manuals`,
      '--home-app.organizer.manuals.allow-local-links=true',
      `--logging.file.name=${dataFolder}/${module}.log`,
      ...(lookupUrl ? lookupArguments(lookupUrl) : []),
      ...(scannerRelay ? scannerArguments() : []),
    ],
    { stdio: 'inherit', env: { ...process.env, LOCALAPPDATA: dataFolder } },
  );
  const exited = new Promise((done) => backend.on('exit', (code) => done(code ?? 0)));
  return {
    exited,
    ready: () => waitUntilHealthy(port, exited),
    stop: async () => {
      const shutdown = await fetch(`http://localhost:${port}/actuator/shutdown`, {
        method: 'POST',
      }).catch(() => null);
      if (!shutdown?.ok) {
        backend.kill();
      }
      await exited;
    },
  };
}

function scannerArguments() {
  return [
    '--books.scanner.relay=supabase',
    '--books.scanner.project-url=https://e2e.supabase.co',
    '--books.scanner.publishable-key=sb_publishable_e2e',
  ];
}

function lookupArguments(lookupUrl) {
  return [
    `--books.lookup.national-library-url=${lookupUrl}/bn`,
    `--books.lookup.library-of-congress-url=${lookupUrl}/loc`,
    `--books.lookup.e-isbn-url=${lookupUrl}/eisbn`,
    `--books.lookup.open-library-url=${lookupUrl}/openlibrary`,
    `--books.lookup.open-library-covers-url=${lookupUrl}/covers`,
    `--books.lookup.wikidata-url=${lookupUrl}/wikidata`,
    `--books.lookup.internet-archive-url=${lookupUrl}/ia`,
    '--books.lookup.gap-between-calls=0s',
    '--books.lookup.allow-local-links=true',
    `--home-app.sport.web.routing-address=${lookupUrl}/valhalla/route`,
    `--home-app.sport.web.heights-address=${lookupUrl}/valhalla/height`,
    `--home-app.sport.web.chess-address=${lookupUrl}/pub`,
    `--home-app.sport.games.steam-address=${lookupUrl}/steam`,
    `--home-app.sport.games.leetify-address=${lookupUrl}/leetify`,
    `--home-app.sport.games.riot-region-address=${lookupUrl}/riot-europe`,
    `--home-app.sport.games.riot-server-addresses.EUNE=${lookupUrl}/riot-eune`,
    `--home-app.sport.games.riot-server-addresses.EUW=${lookupUrl}/riot-euw`,
    `--home-app.sport.games.riot-pictures-address=${lookupUrl}/ddragon`,
    `--home-app.sport.games.pro.server-addresses.EUW=${lookupUrl}/riot-pro-euw`,
    `--home-app.sport.games.pro.server-addresses.KR=${lookupUrl}/riot-pro-kr`,
    `--home-app.sport.games.pro.region-addresses.EUW=${lookupUrl}/riot-pro-europe`,
    `--home-app.sport.games.pro.region-addresses.KR=${lookupUrl}/riot-pro-asia`,
    '--home-app.sport.games.pro-every=PT1S',
    `--home-app.sport.games.rank-crest-address=${lookupUrl}/crests/{tier}.svg`,
    '--home-app.sport.games.keys.steam=steam-key-12345',
    '--home-app.sport.games.keys.leetify=leetify-key-12345',
    '--home-app.sport.games.keys.riot=RGAPI-e2e-key',
    `--trips.rates.address=${lookupUrl}/nbp`,
    ...['street', 'topographic', 'hiking-trails', 'cycling-trails'].map(
      (layer) =>
        `--home-app.sport.maps.${layer}.address=${lookupUrl}/tiles/${layer}/{z}/{x}/{y}.png`,
    ),
  ];
}

async function waitUntilHealthy(port, exited) {
  let stopped = false;
  exited.then(() => (stopped = true));
  for (let attempt = 0; attempt < HEALTH_TRIES && !stopped; attempt++) {
    const healthy = await fetch(`http://localhost:${port}/actuator/health`)
      .then((response) => response.ok)
      .catch(() => false);
    if (healthy) {
      return;
    }
    await new Promise((pause) => setTimeout(pause, HEALTH_PAUSE_MS));
  }
  throw new Error(`The backend on port ${port} did not become healthy`);
}
