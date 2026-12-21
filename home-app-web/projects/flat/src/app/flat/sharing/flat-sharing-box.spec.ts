import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ConfirmService, ToastService } from '@home-app/shell';
import { of } from 'rxjs';
import { translationTesting } from '../../../testing/translation-testing';
import { FlatApiService } from '../data/flat-api.service';
import { Sharing } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { FlatSharingBox } from './flat-sharing-box';

const OWN: Sharing = { state: 'OWN', invitationsAvailable: true, invited: false };

describe('FlatSharingBox', () => {
  const sharing = signal(OWN);
  const ask = vi.fn();
  const load = vi.fn();
  const invite = vi.fn(() => of('mieszkanie-abc'));
  const connect = vi.fn(() => of({ ...OWN, state: 'CONNECTED' }));
  const disconnect = vi.fn(() => of(OWN));

  function open(shared: Sharing): HTMLElement {
    sharing.set(shared);
    TestBed.configureTestingModule({
      imports: [translationTesting, FlatSharingBox],
      providers: [
        { provide: FlatService, useValue: { sharing, load } },
        { provide: FlatApiService, useValue: { invite, connect, disconnect } },
        { provide: ConfirmService, useValue: { ask } },
        { provide: ToastService, useValue: { show: vi.fn() } },
      ],
    });
    const fixture = TestBed.createComponent(FlatSharingBox);
    fixture.autoDetectChanges();
    return fixture.nativeElement;
  }

  const find = <T extends HTMLElement>(page: HTMLElement, id: string) =>
    page.querySelector<T>(`[data-testid="${id}"]`);

  function type(page: HTMLElement, id: string, text: string): void {
    const input = find<HTMLInputElement>(page, id);
    if (input) {
      input.value = text;
      input.dispatchEvent(new Event('input'));
    }
  }

  beforeEach(() => vi.clearAllMocks());

  it('gives a code for the other computer', async () => {
    const page = open(OWN);
    type(page, 'sharing-name', 'Ola');
    find(page, 'sharing-invite')?.click();
    await TestBed.inject(FlatService);
    TestBed.tick();

    expect(invite).toHaveBeenCalledWith('Ola');
    expect(find<HTMLInputElement>(page, 'sharing-new-code')?.value).toBe('mieszkanie-abc');
  });

  it('does not offer a code when others cannot reach the database', () => {
    const page = open({ ...OWN, invitationsAvailable: false });

    expect(find(page, 'sharing-invite')).toBeNull();
    expect(find(page, 'sharing-code')).not.toBeNull();
  });

  it('connects with a code', () => {
    const page = open({ ...OWN, invitationsAvailable: false });
    type(page, 'sharing-name', 'Adam');
    type(page, 'sharing-code', ' mieszkanie-abc ');
    find(page, 'sharing-connect')?.click();

    expect(connect).toHaveBeenCalledWith({ name: 'Adam', code: 'mieszkanie-abc' });
    expect(load).toHaveBeenCalled();
  });

  it('asks for a name first', () => {
    const page = open(OWN);
    find(page, 'sharing-invite')?.click();
    TestBed.tick();

    expect(invite).not.toHaveBeenCalled();
    expect(page.querySelector('[role="alert"]')).not.toBeNull();
  });

  it.each(['CONNECTED', 'UNREACHABLE', 'OUTDATED'] as const)(
    'can always disconnect when %s, after a question',
    (state) => {
      const page = open({ ...OWN, state, invitationsAvailable: false });
      find(page, 'sharing-disconnect')?.click();
      expect(disconnect).not.toHaveBeenCalled();

      ask.mock.calls[0][0].onConfirm();

      expect(disconnect).toHaveBeenCalled();
    },
  );
});
