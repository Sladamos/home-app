import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { OrganizerWarrantyView } from '../../api/organizer';
import { DraftProof, WarrantyPlan } from './warranty-models';
import { WarrantyService } from './warranty.service';

const API = '/api/organizer';
const PLAN: WarrantyPlan = {
  id: 'pralka',
  name: 'Pralka',
  shop: '',
  description: '',
  boughtOn: '',
  validUntil: '2030-07-14',
  reminder: null,
  equipmentId: '',
};
const PHOTO = { name: 'paragon.jpg', kind: 'JPEG', url: 'blob:a' } as const;

function view(...proofs: readonly string[]): OrganizerWarrantyView {
  return {
    id: 'pralka',
    name: 'Pralka',
    shop: 'x-kom',
    description: '',
    validUntil: '2030-07-14',
    reminder: { beforeCount: 1, beforeUnit: 'MONTH', day: '2030-06-14' },
    proofs: proofs.map((id) => ({ id, name: `${id}.jpg`, kind: 'JPEG' })),
  };
}

describe('WarrantyService', () => {
  let warrantyService: WarrantyService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    warrantyService = TestBed.inject(WarrantyService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function answerContents(...warranties: OrganizerWarrantyView[]): void {
    backend.expectOne(`${API}/warranties`).flush(warranties);
    backend.expectOne(`${API}/warranty-trash`).flush([]);
  }

  function added(id: string): DraftProof {
    return { ...PHOTO, id, content: new Blob([id]) };
  }

  function proofRequest(method: string, id: string) {
    return backend.expectOne(
      (request) =>
        request.method === method && request.url === `${API}/warranties/pralka/proofs/${id}`,
    );
  }

  it('reads warranties with addresses of their proofs', () => {
    warrantyService.load();
    expect(warrantyService.loading()).toBe('LOADING');
    answerContents(view('a'));

    expect(warrantyService.loading()).toBe('READY');
    expect(warrantyService.warrantyOf('pralka')).toEqual({
      ...PLAN,
      shop: 'x-kom',
      reminder: { before: { count: 1, unit: 'MONTH' }, day: '2030-06-14' },
      proofs: [{ id: 'a', name: 'a.jpg', kind: 'JPEG', url: `${API}/warranties/pralka/proofs/a` }],
    });
  });

  it('keeps what it knows when only a later read fails', () => {
    warrantyService.load();
    answerContents(view());
    warrantyService.reload();
    backend.expectOne(`${API}/warranties`).error(new ProgressEvent('error'));
    backend.match(() => true);

    expect(warrantyService.loading()).toBe('READY');
    expect(warrantyService.warranties()).toHaveLength(1);
  });

  it('saves the warranty first, then new proofs in their order, then removes the old ones', () => {
    warrantyService.load();
    answerContents(view('old', 'kept'));
    const saved = vi.fn();
    const kept: DraftProof = { ...PHOTO, id: 'kept', content: null };

    warrantyService.save(PLAN, [kept, added('b'), added('c')]).subscribe({ complete: saved });

    const saving = backend.expectOne(`${API}/warranties/pralka`);
    expect(saving.request.body).toEqual({
      name: 'Pralka',
      shop: '',
      description: '',
      validUntil: '2030-07-14',
    });
    saving.flush(null);
    const first = proofRequest('PUT', 'b');
    expect(first.request.params.get('name')).toBe('paragon.jpg');
    expect(first.request.body).toBeInstanceOf(Blob);
    first.flush(null);
    proofRequest('PUT', 'c').flush(null);
    proofRequest('DELETE', 'old').flush(null);
    expect(saved).not.toHaveBeenCalled();
    answerContents(view('kept', 'b', 'c'));

    expect(saved).toHaveBeenCalledOnce();
    expect(warrantyService.warrantyOf('pralka')?.proofs).toHaveLength(3);
  });

  it('finishes with the second try what a broken connection stopped', () => {
    const failed = vi.fn();
    const proofs = [added('b'), added('c')];
    warrantyService.save(PLAN, proofs).subscribe({ error: failed });
    backend.expectOne(`${API}/warranties/pralka`).flush(null);
    proofRequest('PUT', 'b').flush(null);
    proofRequest('PUT', 'c').error(new ProgressEvent('error'));
    expect(failed).toHaveBeenCalledOnce();
    answerContents(view('b'));

    warrantyService.save(PLAN, proofs.slice(1)).subscribe();
    backend.expectOne(`${API}/warranties/pralka`).flush(null);
    proofRequest('PUT', 'c').flush(null);
    proofRequest('DELETE', 'b').flush(null);
    answerContents(view('c'));

    expect(warrantyService.warrantyOf('pralka')?.proofs.map(({ id }) => id)).toEqual(['c']);
  });
});
