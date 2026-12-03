import { existsSync, readFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { join, resolve } from 'node:path';

const samples = resolve('../home-app-books/src/test/resources/lookup');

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
  if (url.pathname.startsWith('/bn/')) {
    return sample(`bn-${isbn}.json`) ?? sample('bn-nothing.json');
  }
  if (url.pathname.startsWith('/eisbn/')) {
    return sample(`eisbn-${isbn}.xml`) ?? sample('eisbn-empty.xml');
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
  return path.endsWith('.xml') ? 'application/xml' : 'application/json';
}

export function startLookupStub(port) {
  const server = createServer((request, response) => {
    const file = fileFor(new URL(request.url ?? '/', `http://localhost:${port}`));
    if (!file) {
      response.writeHead(404).end();
      return;
    }
    response.writeHead(200, { 'Content-Type': contentTypeOf(file) }).end(readFileSync(file));
  });
  server.listen(port);
  return server;
}
