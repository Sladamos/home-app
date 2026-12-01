import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MemoryStorage } from '../testing/memory-storage';
import { translationTesting } from '../testing/translation-testing';
import { App } from './app';
import { APP_STORAGE } from './core/browser-tokens';

describe('App', () => {
  it('shows the header above the routed page', async () => {
    TestBed.configureTestingModule({
      imports: [App, translationTesting],
      providers: [provideRouter([]), { provide: APP_STORAGE, useValue: new MemoryStorage() }],
    });
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;

    expect(page.querySelector('app-header')).not.toBeNull();
    expect(page.querySelector('main router-outlet')).not.toBeNull();
    expect(page.querySelector('app-toast-host')).not.toBeNull();
    expect(page.querySelector('app-confirm-host')).not.toBeNull();
  });
});
