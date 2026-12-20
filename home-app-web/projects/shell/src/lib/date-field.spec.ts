import { ComponentFixture, TestBed } from '@angular/core/testing';
import { translationTesting } from '../testing/translation-testing';
import { ClockService } from './core/clock.service';
import { DateField } from './date-field';

const BEFORE = '2026-12-01';

describe('DateField', () => {
  let fixture: ComponentFixture<DateField>;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [DateField, translationTesting()],
      providers: [{ provide: ClockService, useValue: { today: () => '2026-12-20' } }],
    });
    fixture = TestBed.createComponent(DateField);
    fixture.componentRef.setInput('value', BEFORE);
    fixture.componentRef.setInput('allowFuture', true);
    document.body.append(fixture.nativeElement);
    await fixture.whenStable();
    button()?.click();
    await fixture.whenStable();
  });

  afterEach(() => fixture.nativeElement.remove());

  const button = () => fixture.nativeElement.querySelector('button') as HTMLButtonElement | null;
  const field = () => fixture.nativeElement.querySelector('input') as HTMLInputElement | null;
  const value = () => fixture.componentInstance.value();

  async function type(text: string): Promise<void> {
    const input = field()!;
    input.value = text;
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  async function press(key: string): Promise<KeyboardEvent> {
    const event = new KeyboardEvent('keydown', { key, bubbles: true, cancelable: true });
    field()!.dispatchEvent(event);
    await fixture.whenStable();
    return event;
  }

  it('opens with the date ready to be typed over', () => {
    expect(document.activeElement).toBe(field());
    expect(field()?.value).toBe('01.12.2026');
    expect(field()?.selectionEnd).toBe(10);
  });

  it('takes a typed date on Enter without sending the form', async () => {
    await type('25082026');
    expect(value()).toBe(BEFORE);

    const enter = await press('Enter');

    expect(value()).toBe('2026-08-25');
    expect(enter.defaultPrevented).toBe(true);
    expect(field()).toBeNull();
    expect(document.activeElement).toBe(button());
  });

  it('takes a typed date on Tab and lets the focus go on', async () => {
    await type('25.8.26');

    const tab = await press('Tab');

    expect(value()).toBe('2026-08-25');
    expect(tab.defaultPrevented).toBe(false);
    expect(field()).toBeNull();
  });

  it('takes a typed date when something else is clicked but not the field itself', async () => {
    await type('25082026');
    field()!.click();
    await fixture.whenStable();
    expect(field()).not.toBeNull();

    document.body.click();
    await fixture.whenStable();

    expect(value()).toBe('2026-08-25');
    expect(field()).toBeNull();
  });

  it('keeps the date from before when the typed one is not whole', async () => {
    await type('2508202');
    document.body.click();
    await fixture.whenStable();

    expect(value()).toBe(BEFORE);
  });

  it('goes back to the date from before on Escape and closes nothing else', async () => {
    const heard = vi.fn();
    document.body.addEventListener('keydown', heard);
    await type('25082026');
    await press('Escape');
    document.body.removeEventListener('keydown', heard);

    expect(value()).toBe(BEFORE);
    expect(field()).toBeNull();
    expect(heard).not.toHaveBeenCalled();
  });

  it('marks a date that does not exist and stays open', async () => {
    await type('31022026');
    expect(field()?.getAttribute('aria-invalid')).toBe('true');
    await type('31');
    expect(field()?.getAttribute('aria-invalid')).toBeNull();

    await press('Enter');

    expect(field()?.getAttribute('aria-invalid')).toBe('true');
    expect(value()).toBe(BEFORE);
  });

  it('can be emptied only when no date is allowed', async () => {
    await type('');
    await press('Enter');
    expect(value()).toBe(BEFORE);

    fixture.componentRef.setInput('allowEmpty', true);
    await press('Enter');
    expect(value()).toBe('');
  });
});
