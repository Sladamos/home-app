import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CURRENT_MODULE, HomeAppModule } from './home-app-module';
import { InstalledModulesService } from './installed-modules.service';

const LIBRARY: HomeAppModule = {
  id: 'books',
  path: '/books',
  icon: 'book',
  accent: 'violet',
  names: { pl: 'Biblioteka', en: 'Library' },
};

const FINANCE: HomeAppModule = {
  id: 'finance',
  path: '/finance',
  icon: 'dollar',
  accent: 'teal',
  names: { pl: 'Finanse', en: 'Finance' },
};

describe('InstalledModulesService', () => {
  function installedModulesService(): InstalledModulesService {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: CURRENT_MODULE, useValue: LIBRARY },
      ],
    });
    return TestBed.inject(InstalledModulesService);
  }

  it('knows the current module before HomeApp answers', () => {
    const service = installedModulesService();

    expect(service.modules()).toEqual([LIBRARY]);
  });

  it('lists the modules HomeApp has installed', () => {
    const service = installedModulesService();

    service.load();
    TestBed.inject(HttpTestingController).expectOne('/api/core/modules').flush([LIBRARY, FINANCE]);

    expect(service.modules()).toEqual([LIBRARY, FINANCE]);
  });

  it('keeps the current module when HomeApp cannot list the modules', () => {
    const service = installedModulesService();

    service.load();
    TestBed.inject(HttpTestingController)
      .expectOne('/api/core/modules')
      .flush(null, { status: 500, statusText: 'Server Error' });

    expect(service.modules()).toEqual([LIBRARY]);
  });
});
