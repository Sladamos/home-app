import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { OrganizerEquipmentView } from '../../api/organizer';
import { WarrantyService } from '../warranty/warranty.service';
import { EquipmentChange } from './equipment-models';
import { EquipmentService } from './equipment.service';

const API = '/api/organizer';
const WASHER = `${API}/equipment/washer`;
const UNCHANGED: EquipmentChange = {
  plan: {
    id: 'washer',
    name: 'Pralka',
    model: '',
    serialNumber: '',
    description: '',
    boughtOn: '',
    manualLink: '',
  },
  photo: null,
  manualFile: null,
  warrantyIds: [],
};

function view(change: Partial<OrganizerEquipmentView> = {}): OrganizerEquipmentView {
  return {
    id: 'washer',
    name: 'Pralka',
    model: '',
    serialNumber: '',
    description: '',
    manual: {},
    entries: [],
    ...change,
  };
}

describe('EquipmentService', () => {
  let equipmentService: EquipmentService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    equipmentService = TestBed.inject(EquipmentService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function answerEquipment(...equipment: OrganizerEquipmentView[]): void {
    backend.expectOne(`${API}/equipment`).flush(equipment);
    backend.expectOne(`${API}/equipment-trash`).flush([]);
  }

  function answerWarranties(...ids: readonly string[]): void {
    const warranties = ids.map((id) => ({
      id,
      name: id,
      shop: '',
      description: '',
      validUntil: '2030-07-14',
      proofs: [],
      equipmentId: 'washer',
    }));
    backend.expectOne(`${API}/warranties`).flush(warranties);
    backend.expectOne(`${API}/warranty-trash`).flush([]);
  }

  function load(...equipment: OrganizerEquipmentView[]): void {
    equipmentService.load();
    answerEquipment(...equipment);
  }

  function manualPut() {
    return backend.expectOne(
      (request) => request.method === 'PUT' && request.url === `${WASHER}/manual`,
    );
  }

  it('reads equipment with the address of its photo', () => {
    equipmentService.load();
    expect(equipmentService.loading()).toBe('LOADING');
    const entries = [{ id: 'e', day: '2026-11-22', text: 'Filtr' }];
    answerEquipment(
      view({ photoId: 'p', boughtOn: '2025-07-14', manual: { fileName: 'a.pdf' }, entries }),
    );

    expect(equipmentService.loading()).toBe('READY');
    expect(equipmentService.equipmentOf('washer')).toEqual({
      ...view({ boughtOn: '2025-07-14', entries }),
      photo: { id: 'p', url: `${WASHER}/photos/p` },
      manual: { link: '', fileName: 'a.pdf' },
    });
  });

  it('reads what is missing as empty texts', () => {
    const missing = { boughtOn: null, photoId: null, manual: { link: null, fileName: null } };
    load({ ...view(), ...missing } as unknown as OrganizerEquipmentView);

    expect(equipmentService.equipmentOf('washer')).toMatchObject({
      boughtOn: '',
      photo: null,
      manual: { link: '', fileName: '' },
    });
  });

  it('keeps what it knows when only a later read fails', () => {
    load(view());
    equipmentService.reload();
    backend.expectOne(`${API}/equipment`).error(new ProgressEvent('error'));
    backend.match(() => true);

    expect(equipmentService.loading()).toBe('READY');
    expect(equipmentService.equipment()).toHaveLength(1);
  });

  it('saves the equipment first, then its photo, manual and warranties', () => {
    const saved = vi.fn();
    const change: EquipmentChange = {
      plan: { ...UNCHANGED.plan, boughtOn: '2025-07-14', manualLink: 'https://bosch.pl/a.pdf' },
      photo: { id: 'new', url: 'blob:a', content: new Blob(['photo']) },
      manualFile: { name: 'instrukcja.pdf', content: new Blob(['pdf']) },
      warrantyIds: ['w'],
    };
    equipmentService.save(change).subscribe({ complete: saved });

    const saving = backend.expectOne(WASHER);
    expect(saving.request.body).toEqual({
      name: 'Pralka',
      model: '',
      serialNumber: '',
      description: '',
      boughtOn: '2025-07-14',
      manualLink: 'https://bosch.pl/a.pdf',
    });
    saving.flush(null);
    backend.expectOne(`${WASHER}/photos/new`).flush(null);
    const manual = manualPut();
    expect(manual.request.params.get('name')).toBe('instrukcja.pdf');
    manual.flush(null);
    const pinning = backend.expectOne(`${WASHER}/warranties`);
    expect(pinning.request.body).toEqual({ warrantyIds: ['w'] });
    pinning.flush(null);
    expect(saved).not.toHaveBeenCalled();
    answerEquipment(view());
    answerWarranties('w');

    expect(saved).toHaveBeenCalledOnce();
  });

  it('sends only what changed', () => {
    load(view({ photoId: 'p', manual: { fileName: 'a.pdf' } }));
    const photo = { id: 'p', url: `${WASHER}/photos/p`, content: null };
    const manualFile = { name: 'a.pdf', content: null };
    equipmentService.save({ ...UNCHANGED, photo, manualFile }).subscribe();

    backend.expectOne(WASHER).flush(null);
    answerEquipment(view());
    answerWarranties();
  });

  it('removes the photo, the file and the warranties taken off in the form', () => {
    load(view({ photoId: 'p', manual: { fileName: 'a.pdf' } }));
    TestBed.inject(WarrantyService).refresh().subscribe();
    answerWarranties('w');
    equipmentService.save(UNCHANGED).subscribe();

    backend.expectOne(WASHER).flush(null);
    const photo = backend.expectOne(`${WASHER}/photos/p`);
    expect(photo.request.method).toBe('DELETE');
    photo.flush(null);
    const manual = backend.expectOne(`${WASHER}/manual`);
    expect(manual.request.method).toBe('DELETE');
    manual.flush(null);
    const pinning = backend.expectOne(`${WASHER}/warranties`);
    expect(pinning.request.body).toEqual({ warrantyIds: [] });
    pinning.flush(null);
    answerEquipment(view());
    answerWarranties();
  });

  it('reads again after a save that was broken in the middle', () => {
    const failed = vi.fn();
    const photo = { id: 'new', url: 'blob:a', content: new Blob(['photo']) };
    equipmentService.save({ ...UNCHANGED, photo }).subscribe({ error: failed });
    backend.expectOne(WASHER).flush(null);
    backend.expectOne(`${WASHER}/photos/new`).error(new ProgressEvent('error'));

    expect(failed).toHaveBeenCalledOnce();
    answerEquipment(view());
  });

  it('downloads the manual on the server and then knows its name', () => {
    load(view({ manual: { link: 'https://bosch.pl/a.pdf' } }));
    equipmentService.downloadManual('washer').subscribe();

    backend.expectOne(`${WASHER}/manual-download`).flush(null);
    answerEquipment(view({ manual: { link: 'https://bosch.pl/a.pdf', fileName: 'a.pdf' } }));

    expect(equipmentService.equipmentOf('washer')?.manual.fileName).toBe('a.pdf');
  });
});
