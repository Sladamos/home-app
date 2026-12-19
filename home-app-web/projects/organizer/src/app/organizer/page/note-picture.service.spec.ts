import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ToastService } from '@home-app/shell';
import { PhotoFileService } from '../shared/photo-file.service';
import { NotePictureService } from './note-picture.service';

const UNAVAILABLE = { status: 503, statusText: 'Service Unavailable' };

describe('NotePictureService', () => {
  const jpeg = new Blob(['jpeg']);
  const photo = new File(['photo'], 'plan.png', { type: 'image/png' });
  const broken = new File(['broken'], 'umowa.png', { type: 'image/png' });
  let notePictureService: NotePictureService;
  let backend: HttpTestingController;

  beforeEach(() => {
    const jpegOf = (file: File) => Promise.resolve(file === photo ? jpeg : null);
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: PhotoFileService, useValue: { jpegOf } },
      ],
    });
    notePictureService = TestBed.inject(NotePictureService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('gives the picture only after it is stored', async () => {
    const added: string[] = [];
    const adding = notePictureService.add([photo], (id) => added.push(id));
    const request = await vi.waitFor(() => backend.expectOne({ method: 'PUT' }));
    expect(request.request.body).toBe(jpeg);
    expect(added).toEqual([]);
    expect(notePictureService.adding()).toBe(true);

    request.flush(null);
    await adding;

    expect(added.map((id) => notePictureService.urlOf(id))).toEqual([request.request.url]);
    expect(notePictureService.adding()).toBe(false);
  });

  it('tells which file is not a picture and adds the others', async () => {
    const added: string[] = [];
    const adding = notePictureService.add([broken, photo], (id) => added.push(id));
    const request = await vi.waitFor(() => backend.expectOne({ method: 'PUT' }));
    expect(TestBed.inject(ToastService).current()?.params).toEqual({ name: 'umowa.png' });

    request.flush(null);
    await adding;

    expect(added).toHaveLength(1);
  });

  it('adds nothing when the picture could not be stored', async () => {
    const added: string[] = [];
    const adding = notePictureService.add([photo], (id) => added.push(id));
    const request = await vi.waitFor(() => backend.expectOne({ method: 'PUT' }));

    request.flush(null, UNAVAILABLE);
    await adding;
    await notePictureService.settled();

    expect(added).toEqual([]);
    expect(TestBed.inject(ToastService).current()).not.toBeNull();
    expect(notePictureService.adding()).toBe(false);
  });
});
