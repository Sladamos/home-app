import { Server, createServer } from 'node:http';
import { AddressInfo } from 'node:net';

interface ManualPage {
  readonly title: string;
  readonly text: string;
}

const CATALOG = 1;
const PAGES = 2;
const FONT = 3;
const OUTLINE = 4;
const FIRST_PAGE = 5;
const OBJECTS_OF_PAGE = 3;

export const MANUAL: readonly ManualPage[] = [
  { title: 'Safety', text: 'Read it before the first use' },
  { title: 'Washing', text: 'Clean the filter once a month' },
  { title: 'Cleaning', text: 'The filter is behind the cover' },
];

export function manualPdf(pages: readonly ManualPage[] = MANUAL): Buffer {
  const pageNumber = (index: number) => FIRST_PAGE + index * OBJECTS_OF_PAGE;
  const chapterNumber = (index: number) => pageNumber(index) + 2;
  const last = pages.length - 1;
  const objects = [
    `<< /Type /Catalog /Pages ${PAGES} 0 R /Outlines ${OUTLINE} 0 R >>`,
    `<< /Type /Pages /Count ${pages.length} /Kids [${pages.map((_, index) => `${pageNumber(index)} 0 R`).join(' ')}] >>`,
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>',
    `<< /Type /Outlines /Count ${pages.length} /First ${chapterNumber(0)} 0 R /Last ${chapterNumber(last)} 0 R >>`,
    ...pages.flatMap(({ title, text }, index) => {
      const drawn = `BT /F1 24 Tf 72 720 Td (${title}) Tj 0 -40 Td /F1 14 Tf (${text}) Tj ET`;
      const previous = index > 0 ? `/Prev ${chapterNumber(index - 1)} 0 R` : '';
      const next = index < last ? `/Next ${chapterNumber(index + 1)} 0 R` : '';
      return [
        `<< /Type /Page /Parent ${PAGES} 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 ${FONT} 0 R >> >> /Contents ${pageNumber(index) + 1} 0 R >>`,
        `<< /Length ${drawn.length} >>\nstream\n${drawn}\nendstream`,
        `<< /Title (${title}) /Parent ${OUTLINE} 0 R ${previous} ${next} /Dest [${pageNumber(index)} 0 R /Fit] >>`,
      ];
    }),
  ];
  let written = '%PDF-1.7\n';
  const places = objects.map((object, index) => {
    const place = written.length;
    written += `${index + 1} 0 obj\n${object}\nendobj\n`;
    return place;
  });
  const entries = places.map((place) => `${String(place).padStart(10, '0')} 00000 n \n`);
  const table = `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n${entries.join('')}`;
  const trailer = `trailer\n<< /Size ${objects.length + 1} /Root ${CATALOG} 0 R >>`;
  return Buffer.from(
    `${written}${table}${trailer}\nstartxref\n${written.length}\n%%EOF\n`,
    'latin1',
  );
}

export function manualFile(name: string) {
  return { name, mimeType: 'application/pdf', buffer: manualPdf() };
}

export class ManualSite {
  private readonly server: Server = createServer(({ url }, response) => {
    if (url === '/washer.pdf') {
      response.setHeader('Content-Type', 'application/pdf');
      response.end(manualPdf());
      return;
    }
    response.setHeader('Content-Type', 'text/html');
    response.end('<h1>Support</h1>');
  });

  async start(): Promise<void> {
    await new Promise<void>((done) => this.server.listen(0, '127.0.0.1', done));
  }

  async stop(): Promise<void> {
    await new Promise((done) => this.server.close(done));
  }

  address(path: string): string {
    return `http://127.0.0.1:${(this.server.address() as AddressInfo).port}/${path}`;
  }
}
