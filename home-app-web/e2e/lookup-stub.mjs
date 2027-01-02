import { existsSync, readFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { join, resolve } from 'node:path';
import { gamesAnswer, isGamePicture } from './games-stub.mjs';

const samples = resolve('../home-app-books/src/test/resources/lookup');
const sampleCover = 'cover-9788375780598.jpg';
const fixtures = resolve('e2e/fixtures');
const otherEditionCovers = {
  13964639: join(fixtures, 'other-edition-cover-a.png'),
  12106581: join(fixtures, 'other-edition-cover-b.png'),
};

function isbnIn(query) {
  return query.match(/(\d{13}|\d{9}[\dX])/)?.[1] ?? '';
}

function sample(name) {
  const path = join(samples, name);
  return existsSync(path) ? path : null;
}

function fileFor(url) {
  const query = decodeURIComponent(url.search);
  const isbn = isbnIn(query);
  if (url.pathname.startsWith('/bn/') && query.includes('title=')) {
    return sample(query.includes('title=Zostań') ? 'bn-search-zostan.json' : 'bn-nothing.json');
  }
  if (url.pathname.startsWith('/bn/')) {
    return sample(`bn-${isbn}.json`) ?? sample('bn-nothing.json');
  }
  if (url.pathname.endsWith('/advancedsearch.php')) {
    return sample(query.includes('title:(Potop)') ? 'ia-search-potop.json' : 'ia-nothing.json');
  }
  if (url.pathname.startsWith('/ia/')) {
    return sample(sampleCover);
  }
  if (url.pathname.startsWith('/loc')) {
    return sample(`loc-${isbn}.xml`) ?? sample('loc-nothing.xml');
  }
  if (url.pathname.startsWith('/openlibrary/') && query.includes('jscmd=details')) {
    return sample(`ol-details-${isbn}.json`) ?? sample('ol-nothing.json');
  }
  if (url.pathname.startsWith('/eisbn/')) {
    return sample(`eisbn-${isbn}.xml`) ?? sample('eisbn-empty.xml');
  }
  if (url.pathname.endsWith('/search.json') && query.includes('title=Zostań')) {
    return sample('ol-search-zostan.json');
  }
  if (url.pathname.endsWith('/search.json')) {
    return sample(query.includes('title=Folwark') ? 'ol-search-folwark.json' : 'ol-nothing.json');
  }
  if (url.pathname.startsWith('/covers/b/id/')) {
    const coverId = url.pathname.match(/\/b\/id\/(\d+)/)?.[1] ?? '';
    return otherEditionCovers[coverId] ?? sample(sampleCover);
  }
  if (url.pathname.startsWith('/elibri/')) {
    return sample(sampleCover);
  }
  if (url.pathname.startsWith('/openlibrary/')) {
    return sample(`ol-${isbn}.json`) ?? sample('ol-nothing.json');
  }
  if (url.pathname.startsWith('/covers/')) {
    return sample(`cover-${isbnIn(url.pathname)}.jpg`);
  }
  if (url.pathname.startsWith('/wikidata/')) {
    if (query.includes('"978-83-7578-059-8"')) {
      return sample('wikidata-edition.json');
    }
    return sample(
      query.includes('wd:Q110944992') ? 'wikidata-details.json' : 'wikidata-nothing.json',
    );
  }
  return null;
}

function contentTypeOf(path) {
  if (path.endsWith('.jpg')) {
    return 'image/jpeg';
  }
  if (path.endsWith('.png')) {
    return 'image/png';
  }
  return path.endsWith('.xml') ? 'application/xml' : 'application/json';
}

function shapeOf(points) {
  let latitude = 0;
  let longitude = 0;
  const written = (value) => {
    let rest = value < 0 ? ~(value << 1) : value << 1;
    let text = '';
    while (rest >= 0x20) {
      text += String.fromCharCode((0x20 | (rest & 0x1f)) + 63);
      rest >>= 5;
    }
    return text + String.fromCharCode(rest + 63);
  };
  return points
    .map(([pointLatitude, pointLongitude]) => {
      const nextLatitude = Math.round(pointLatitude * 1e6);
      const nextLongitude = Math.round(pointLongitude * 1e6);
      const text = written(nextLatitude - latitude) + written(nextLongitude - longitude);
      latitude = nextLatitude;
      longitude = nextLongitude;
      return text;
    })
    .join('');
}

function routeAnswer(url) {
  const [from, to] = JSON.parse(url.searchParams.get('json') ?? '{}').locations;
  const points = [0, 1, 2, 3, 4].map((step) => [
    from.lat + ((to.lat - from.lat) * step) / 4,
    from.lon + ((to.lon - from.lon) * step) / 4,
  ]);
  return {
    trip: { legs: [{ shape: shapeOf(points), elevation_interval: 10, elevation: [1000, 1150] }] },
  };
}

function heightsAnswer(url) {
  const { shape } = JSON.parse(url.searchParams.get('json') ?? '{}');
  return { height: shape.map((_, index) => 1000 + index * 50) };
}

const DAY_SECONDS = 86_400;
const CHESS_OPENINGS = [
  'Italian-Game-Two-Knights',
  'Sicilian-Defense-Najdorf',
  'Caro-Kann-Defense',
];
const CHESS_RESULTS = {
  'Italian-Game-Two-Knights': ['win', 'win', 'agreed', 'win'],
  'Sicilian-Defense-Najdorf': ['checkmated', 'resigned', 'win', 'timeout'],
  'Caro-Kann-Defense': ['win', 'repetition'],
};

function chessGames() {
  const now = Math.floor(Date.now() / 1000);
  const games = CHESS_OPENINGS.flatMap((opening, openingIndex) =>
    CHESS_RESULTS[opening].map((result, index) => ({
      opening,
      result,
      order: openingIndex * 4 + index,
    })),
  );
  return games.map(({ opening, result, order }) => {
    const white = order % 2 === 0;
    const own = { username: 'Ola_K', rating: 1100 + order * 10, result };
    const other = { username: `rival${order}`, rating: 1150 + order, result: 'win' };
    return {
      url: `https://www.chess.com/game/live/${1000 + order}`,
      end_time: now - (40 - order * 3) * DAY_SECONDS,
      rules: 'chess',
      time_class: order === 9 ? 'blitz' : 'rapid',
      eco: `https://www.chess.com/openings/${opening}-3.Bc4`,
      white: white ? own : other,
      black: white ? other : own,
    };
  });
}

function chessAnswer(url) {
  const login = url.pathname.split('/')[3];
  if (login !== 'ola_k') {
    return undefined;
  }
  const base = url.pathname.split('/games')[0];
  if (url.pathname.endsWith('/stats')) {
    return {
      chess_rapid: { last: { rating: 1210 }, best: { rating: 1260 } },
      chess_blitz: { last: { rating: 980 } },
      tactics: { highest: { rating: 1740 } },
    };
  }
  if (url.pathname.endsWith('/games/archives')) {
    const month = new Date().toISOString().slice(0, 7).replace('-', '/');
    return { archives: [`http://localhost${base}/games/${month}`] };
  }
  return { games: chessGames() };
}

function sportAnswer(url) {
  if (url.pathname.startsWith('/pub/player/')) {
    return chessAnswer(url);
  }
  if (url.pathname.startsWith('/valhalla/route')) {
    return routeAnswer(url);
  }
  if (url.pathname.startsWith('/valhalla/height')) {
    return heightsAnswer(url);
  }
  return ratesAnswer(url);
}

const RATES = { EUR: 4.25, USD: 3.9, CZK: 0.17 };

function ratesAnswer(url) {
  const currency = url.pathname.match(/^\/nbp\/a\/([a-z]{3})\/$/i)?.[1]?.toUpperCase();
  const mid = currency ? RATES[currency] : undefined;
  return mid ? { code: currency, rates: [{ mid, effectiveDate: '2026-12-30' }] } : undefined;
}

export function startLookupStub(port) {
  const server = createServer((request, response) => {
    const url = new URL(request.url ?? '/', `http://localhost:${port}`);
    if (url.pathname.startsWith('/pub/player/silent/')) {
      response.writeHead(503).end();
      return;
    }
    const game = gamesAnswer(
      url,
      request.headers['x-riot-token'] ?? request.headers['_leetify_key'],
    );
    if (game) {
      if (game.status) {
        response.writeHead(game.status).end();
        return;
      }
      response
        .writeHead(200, { 'Content-Type': 'application/json' })
        .end(JSON.stringify(game.body));
      return;
    }
    const answer = sportAnswer(url);
    if (answer !== undefined) {
      response.writeHead(200, { 'Content-Type': 'application/json' }).end(JSON.stringify(answer));
      return;
    }
    if (url.pathname.startsWith('/tiles/') || isGamePicture(url)) {
      response
        .writeHead(200, { 'Content-Type': 'image/png' })
        .end(readFileSync(join(fixtures, 'cover.png')));
      return;
    }
    const file = fileFor(new URL(request.url ?? '/', `http://localhost:${port}`));
    if (!file) {
      response.writeHead(404).end();
      return;
    }
    const body = file.endsWith('.xml')
      ? readFileSync(file, 'utf-8').replaceAll('{{stub}}', `http://localhost:${port}`)
      : readFileSync(file);
    response.writeHead(200, { 'Content-Type': contentTypeOf(file) }).end(body);
  });
  server.listen(port);
  return server;
}
