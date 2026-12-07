import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MemoryStorage } from '../testing/memory-storage';
import { translationTesting } from '../testing/translation-testing';
import { APP_STORAGE } from './core/browser-tokens';
import { HomeAppRoot } from './home-app-root';
import { CURRENT_MODULE, HOME_APP_MODULES, HomeAppModule } from './modules/home-app-module';

const LIBRARY: HomeAppModule = {
  id: 'books',
  path: '/books',
  icon: 'book',
  names: { pl: 'Biblioteka', en: 'Library' },
};

describe('HomeAppRoot', () => {
  it('shows the header above the routed page', async () => {
    TestBed.configureTestingModule({
      imports: [HomeAppRoot, translationTesting],
      providers: [
        provideRouter([]),
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: CURRENT_MODULE, useValue: LIBRARY },
        { provide: HOME_APP_MODULES, useValue: [LIBRARY] },
      ],
    });
    const fixture = TestBed.createComponent(HomeAppRoot);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;

    expect(page.querySelector('app-header')).not.toBeNull();
    expect(page.querySelector('main router-outlet')).not.toBeNull();
    expect(page.querySelector('app-toast-host')).not.toBeNull();
    expect(page.querySelector('app-confirm-host')).not.toBeNull();
  });
});
