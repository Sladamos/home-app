import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { APP_STORAGE } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../testing/translation-testing';
import { routes } from './app.routes';

describe('finance routes', () => {
  async function open(url: string): Promise<Router> {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideRouter(routes),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
      ],
    });
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url);
    return TestBed.inject(Router);
  }

  it('opens the finance page at the module address', async () => {
    const router = await open('/');

    expect(router.url).toBe('/');
    expect(document.querySelector('[data-testid="finance-page"]')).not.toBeNull();
  });

  it('brings an unknown address back to the finance page', async () => {
    const router = await open('/nowhere');

    expect(router.url).toBe('/');
  });
});
