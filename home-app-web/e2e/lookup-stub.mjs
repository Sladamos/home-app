import { existsSync, readFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { join, resolve } from 'node:path';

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

function routeAnswer(url) {
  const lonlats = (url.searchParams.get('lonlats') ?? '')
    .split('|')
    .map((pair) => pair.split(',').map(Number));
  const [[fromLongitude, fromLatitude], [toLongitude, toLatitude]] = lonlats;
  const coordinates = [0, 1, 2, 3, 4].map((step) => [
    fromLongitude + ((toLongitude - fromLongitude) * step) / 4,
    fromLatitude + ((toLatitude - fromLatitude) * step) / 4,
    1000 + step * 50,
  ]);
  return { features: [{ geometry: { coordinates } }] };
}

function heightsAnswer(url) {
  const count = (url.searchParams.get('latitude') ?? '').split(',').length;
  return { elevation: Array.from({ length: count }, (_, index) => 900 + index) };
}

function sportAnswer(url) {
  if (url.pathname.startsWith('/brouter')) {
    return routeAnswer(url);
  }
  if (url.pathname.startsWith('/elevation')) {
    return heightsAnswer(url);
  }
  return undefined;
}

export function startLookupStub(port) {
  const server = createServer((request, response) => {
    const url = new URL(request.url ?? '/', `http://localhost:${port}`);
    const answer = sportAnswer(url);
    if (answer !== undefined) {
      response.writeHead(200, { 'Content-Type': 'application/json' }).end(JSON.stringify(answer));
      return;
    }
    if (url.pathname.startsWith('/tiles/')) {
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
