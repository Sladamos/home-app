import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';

describe('finance routes', () => {
  async function open(url: string): Promise<Router> {
    TestBed.configureTestingModule({ providers: [provideRouter(routes)] });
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
