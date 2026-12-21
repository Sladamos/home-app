import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ToastService } from '@home-app/shell';
import { FlatService } from './flat.service';
import { flatNamed, requirementOf } from './flat-testing';

const API = '/api/flat';
const PURCHASE = {
  price: 600000,
  contribution: 120000,
  saved: 0,
  monthlySaving: 0,
  interest: 7,
  years: 25,
  extraCosts: 6,
  doneSteps: [],
};
const OWN = { state: 'OWN', invitationsAvailable: true, invited: false };

describe('FlatService', () => {
  const show = vi.fn();
  let flatService: FlatService;
  let backend: HttpTestingController;

  beforeEach(() => {
    show.mockClear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ToastService, useValue: { show } },
      ],
    });
    flatService = TestBed.inject(FlatService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function answerContents(flats = [flatNamed('Kwiatowa')]): void {
    backend.expectOne(`${API}/flats`).flush(flats);
    backend.expectOne(`${API}/trash`).flush([]);
    backend.expectOne(`${API}/requirements`).flush([requirementOf('PETS')]);
    backend.expectOne(`${API}/purchase`).flush(PURCHASE);
    backend.expectOne(`${API}/own-furniture`).flush([]);
  }

  function load(): void {
    flatService.load();
    backend.expectOne(`${API}/sharing`).flush(OWN);
    answerContents();
  }

  it('reads everything at once', () => {
    load();

    expect(flatService.loading()).toBe('READY');
    expect(flatService.flats().map(({ name }) => name)).toEqual(['Kwiatowa']);
    expect(flatService.shared()).toBe(false);
  });

  it('does not ask an unreachable database for flats', () => {
    flatService.load();
    backend.expectOne(`${API}/sharing`).flush({ ...OWN, state: 'UNREACHABLE' });

    expect(flatService.loading()).toBe('FAILED');
    expect(flatService.sharing().state).toBe('UNREACHABLE');
  });

  it('keeps what it has when a later read fails', () => {
    load();
    flatService.reload();
    backend.expectOne(`${API}/sharing`).flush(null, { status: 500, statusText: 'Error' });

    expect(flatService.loading()).toBe('READY');
    expect(flatService.flats()).toHaveLength(1);
  });

  it('shows stars at once', () => {
    load();
    flatService.rate('kwiatowa', 4);

    expect(flatService.flatOf('kwiatowa')?.ratings.mine).toBe(4);
    const request = backend.expectOne(`${API}/flats/kwiatowa/rating`);
    expect(request.request.body).toEqual({ stars: 4 });
    request.flush(null);
  });

  it('forgets an answer chosen again', () => {
    load();
    flatService.answer('kwiatowa', 'DAMP', 'BAD');
    backend.expectOne(`${API}/flats/kwiatowa/checks/DAMP`).flush(null);
    expect(flatService.flatOf('kwiatowa')?.checks).toEqual({ DAMP: 'BAD' });

    flatService.answer('kwiatowa', 'DAMP', null);

    expect(flatService.flatOf('kwiatowa')?.checks).toEqual({});
    const request = backend.expectOne(`${API}/flats/kwiatowa/checks/DAMP`);
    expect(request.request.method).toBe('DELETE');
    request.flush(null);
  });

  it('ignores a read that started before a change was kept', () => {
    load();
    flatService.reload();
    backend.expectOne(`${API}/sharing`).flush(OWN);
    flatService.rate('kwiatowa', 4);
    answerContents();

    expect(flatService.flatOf('kwiatowa')?.ratings.mine).toBe(4);
    backend.expectOne(`${API}/flats/kwiatowa/rating`).flush(null);
  });

  it('sends quick changes one after another', () => {
    load();
    flatService.rate('kwiatowa', 4);
    flatService.rate('kwiatowa', 2);

    backend.expectOne(`${API}/flats/kwiatowa/rating`).flush(null);
    const second = backend.expectOne(`${API}/flats/kwiatowa/rating`);

    expect(second.request.body).toEqual({ stars: 2 });
    expect(flatService.changing()).toBe(true);
    second.flush(null);
    expect(flatService.changing()).toBe(false);
  });

  it('says that a change failed and shows what is really kept', () => {
    load();
    flatService.rate('kwiatowa', 4);
    backend
      .expectOne(`${API}/flats/kwiatowa/rating`)
      .flush(null, { status: 503, statusText: 'Error' });

    expect(show).toHaveBeenCalledWith({ messageKey: 'flat.error.unexpected' });
    backend.expectOne(`${API}/sharing`).flush(OWN);
    answerContents();
    expect(flatService.flatOf('kwiatowa')?.ratings.mine).toBe(0);
  });

  it('shows changed requirements at once', () => {
    load();
    flatService.changeRequirement(requirementOf('PETS', { weight: 5, required: true }));

    expect(flatService.requirements()[0]).toEqual(
      requirementOf('PETS', { weight: 5, required: true }),
    );
    const request = backend.expectOne(`${API}/requirements/PETS`);
    expect(request.request.body).toEqual({ weight: 5, required: true });
    request.flush(null);
  });
});
