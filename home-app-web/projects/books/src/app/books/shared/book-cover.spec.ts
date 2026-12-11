import { TestBed } from '@angular/core/testing';
import { BookCover } from './book-cover';

describe('BookCover', () => {
  function coverOf(inputs: Record<string, unknown>): HTMLElement {
    const fixture = TestBed.createComponent(BookCover);
    Object.entries(inputs).forEach(([name, value]) => fixture.componentRef.setInput(name, value));
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('shows the volume after the title when there is no photo', () => {
    const cover = coverOf({ title: 'Dwie Wieże', volume: 2 });

    expect(cover.querySelector('.ct')?.textContent).toBe('Dwie Wieże II');
  });

  it('shows only the title of a book without a volume', () => {
    expect(coverOf({ title: 'Diuna', volume: undefined }).querySelector('.ct')?.textContent).toBe(
      'Diuna',
    );
    expect(coverOf({ title: 'Diuna', volume: '' }).querySelector('.ct')?.textContent).toBe('Diuna');
  });

  it('shows the photo instead of the title', () => {
    const cover = coverOf({ title: 'Dwie Wieże', volume: 2, photoUrl: '/photo' });

    expect(cover.querySelector('.ct')).toBeNull();
    expect(cover.querySelector('img')?.getAttribute('src')).toBe('/photo');
  });
});
