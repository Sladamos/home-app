import { DOCUMENT, Injectable, OnDestroy, inject, signal } from '@angular/core';
import type { EventBus, PDFViewer } from 'pdfjs-dist/legacy/web/pdf_viewer.mjs';
import {
  ManualChapter,
  ManualContentsService,
  OutlineDestination,
} from './manual-contents.service';

const FILES = 'pdfjs/';
const STYLES = 'pdf-viewer.css';
const FITTED = 'auto';
const PERCENT = 100;

export interface ManualMatches {
  readonly current: number;
  readonly total: number;
}

@Injectable()
export class ManualReadingService implements OnDestroy {
  private readonly manualContentsService = inject(ManualContentsService);
  private readonly document = inject(DOCUMENT);

  readonly page = signal(1);
  readonly pages = signal(0);
  readonly zoom = signal(PERCENT);
  readonly chapters = signal<readonly ManualChapter[]>([]);
  readonly matches = signal<ManualMatches | null>(null);

  private pdfViewer: PDFViewer | null = null;
  private eventBus: EventBus | null = null;
  private reading = new AbortController();
  private query = '';

  ngOnDestroy(): void {
    this.close();
  }

  async open(container: HTMLDivElement, url: string): Promise<void> {
    this.close();
    const { signal: abortSignal } = this.reading;
    const [pdfjs] = await Promise.all([
      import('pdfjs-dist/legacy/build/pdf.mjs'),
      this.addStyles(abortSignal),
    ]);
    const viewing = await import('pdfjs-dist/legacy/web/pdf_viewer.mjs');
    abortSignal.throwIfAborted();
    const files = new URL(FILES, this.document.baseURI).href;
    pdfjs.GlobalWorkerOptions.workerSrc = `${files}pdf.worker.min.mjs`;
    const loadingTask = pdfjs.getDocument({
      url,
      cMapUrl: `${files}cmaps/`,
      iccUrl: `${files}iccs/`,
      standardFontDataUrl: `${files}standard_fonts/`,
      wasmUrl: `${files}wasm/`,
    });
    abortSignal.addEventListener('abort', () => void loadingTask.destroy());
    const pdfDocument = await loadingTask.promise;
    const outline = await pdfDocument.getOutline();
    abortSignal.throwIfAborted();

    const eventBus = new viewing.EventBus();
    const linkService = new viewing.PDFLinkService({
      eventBus,
      externalLinkTarget: viewing.LinkTarget.BLANK,
    });
    const findController = new viewing.PDFFindController({ eventBus, linkService });
    const options = { container, eventBus, linkService, findController, abortSignal };
    const pdfViewer = new viewing.PDFViewer(options);
    this.listen(eventBus, pdfViewer);
    this.keepFitted(container, pdfViewer);
    linkService.setViewer(pdfViewer);
    linkService.setDocument(pdfDocument);
    pdfViewer.setDocument(pdfDocument);
    this.pdfViewer = pdfViewer;
    this.eventBus = eventBus;
    this.pages.set(pdfDocument.numPages);

    const pageOf = async (destination: OutlineDestination) => {
      const place =
        typeof destination === 'string'
          ? await pdfDocument.getDestination(destination)
          : destination;
      const target = place?.[0];
      return typeof target === 'number'
        ? target + 1
        : (await pdfDocument.getPageIndex(target as { num: number; gen: number })) + 1;
    };
    const chapters = await this.manualContentsService.contentsOf(outline ?? [], { pageOf });
    abortSignal.throwIfAborted();
    this.chapters.set(chapters);
  }

  close(): void {
    this.reading.abort();
    this.reading = new AbortController();
    this.pdfViewer = null;
    this.eventBus = null;
    this.query = '';
    this.page.set(1);
    this.pages.set(0);
    this.zoom.set(PERCENT);
    this.chapters.set([]);
    this.matches.set(null);
  }

  showPage(page: number): void {
    if (this.pdfViewer && page >= 1 && page <= this.pages()) {
      this.pdfViewer.currentPageNumber = page;
    }
  }

  zoomIn(): void {
    this.pdfViewer?.increaseScale();
  }

  zoomOut(): void {
    this.pdfViewer?.decreaseScale();
  }

  search(query: string): void {
    this.query = query.trim();
    if (!this.query) {
      this.eventBus?.dispatch('findbarclose', { source: this });
      this.matches.set(null);
      return;
    }
    this.find('', false);
  }

  showMatch(previous: boolean): void {
    if (this.query) {
      this.find('again', previous);
    }
  }

  private find(type: string, findPrevious: boolean): void {
    this.eventBus?.dispatch('find', {
      source: this,
      type,
      query: this.query,
      caseSensitive: false,
      entireWord: false,
      highlightAll: true,
      findPrevious,
      matchDiacritics: false,
    });
  }

  private listen(eventBus: EventBus, pdfViewer: PDFViewer): void {
    const showMatches = ({ matchesCount }: { readonly matchesCount: ManualMatches }) => {
      if (this.query) {
        this.matches.set(matchesCount);
      }
    };
    eventBus.on('pagesinit', () => {
      pdfViewer.currentScaleValue = FITTED;
    });
    eventBus.on('pagechanging', ({ pageNumber }: { readonly pageNumber: number }) =>
      this.page.set(pageNumber),
    );
    eventBus.on('scalechanging', ({ scale }: { readonly scale: number }) =>
      this.zoom.set(Math.round(scale * PERCENT)),
    );
    eventBus.on('updatefindmatchescount', showMatches);
    eventBus.on('updatefindcontrolstate', showMatches);
  }

  private keepFitted(container: HTMLDivElement, pdfViewer: PDFViewer): void {
    const { signal: abortSignal } = this.reading;
    const observer = new ResizeObserver(() => {
      if (pdfViewer.currentScaleValue === FITTED) {
        pdfViewer.currentScaleValue = FITTED;
      }
    });
    observer.observe(container);
    abortSignal.addEventListener('abort', () => observer.disconnect());
  }

  private addStyles(abortSignal: AbortSignal): Promise<void> {
    const link = this.document.createElement('link');
    link.rel = 'stylesheet';
    link.href = STYLES;
    abortSignal.addEventListener('abort', () => link.remove());
    return new Promise((resolve, reject) => {
      link.addEventListener('load', () => resolve());
      link.addEventListener('error', () => reject(new Error(STYLES)));
      this.document.head.append(link);
    });
  }
}
