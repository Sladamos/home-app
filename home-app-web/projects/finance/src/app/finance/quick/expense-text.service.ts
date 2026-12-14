import { Injectable, inject } from '@angular/core';
import { ClockService } from '@home-app/shell';
import { ExpensePart, ExpensePurpose } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { OperationDraftService } from '../dialog/operation-draft.service';
import { EVERYDAY_PURCHASES } from './everyday-purchases';

export interface UnderstoodExpense {
  readonly amount: string;
  readonly date: string;
  readonly title: string;
  readonly shop: string;
  readonly fromId: string;
  readonly kindId: string;
  readonly purpose: ExpensePurpose | '';
}

interface Word {
  readonly written: string;
  readonly plain: string;
}

interface Found<T> {
  readonly value: T | undefined;
  readonly rest: readonly Word[];
}

interface Match<T> {
  readonly value: T;
  readonly place: Place;
  readonly exact: boolean;
}

interface Named<T> {
  readonly name: string;
  readonly value: T;
}

interface Place {
  readonly start: number;
  readonly length: number;
}

interface ReadText {
  readonly amount: string | undefined;
  readonly date: string | undefined;
  readonly fromId: string | undefined;
  readonly purpose: ExpensePurpose | undefined;
  readonly rest: readonly Word[];
}

type KindChoice = Pick<UnderstoodExpense, 'kindId' | 'purpose'>;

const WHOLE_OR_WITH_GROSZE = /^\d{1,9}([.,]\d{1,2})?$/;
const WITH_CURRENCY = /^(\d{1,9}(?:[.,]\d{1,2})?)(zl|pln)$/;
const GROSZE = /^\d{1,2}$/;
const CURRENCY_WORDS = ['zl', 'pln', 'zloty', 'zlote', 'zlotych'];
const GROSZE_WORDS = ['gr', 'grosz', 'grosze', 'groszy'];
const PREPOSITIONS = ['w', 'we', 'z', 'ze', 'na', 'za', 'in', 'at', 'from', 'for'];
const DAYS_AGO: Readonly<Record<string, number>> = {
  dzisiaj: 0,
  dzis: 0,
  today: 0,
  wczoraj: 1,
  yesterday: 1,
  przedwczoraj: 2,
};
const WELL_KNOWN_SHOPS = [
  'Allegro',
  'Auchan',
  'Biedronka',
  'Carrefour',
  'Castorama',
  'Decathlon',
  'Kaufland',
  'Leroy Merlin',
  'Lidl',
  'Orlen',
  'Pepco',
  'Rossmann',
  'Stokrotka',
  'Żabka',
];
const PURPOSE_WORDS: Readonly<Record<string, ExpensePurpose>> = {
  musze: 'MUST',
  musimy: 'MUST',
  musialem: 'MUST',
  musialam: 'MUST',
  musielismy: 'MUST',
  must: 'MUST',
  chce: 'WANT',
  chcem: 'WANT',
  chcemy: 'WANT',
  chcialem: 'WANT',
  chcialam: 'WANT',
  chcialbym: 'WANT',
  chcialabym: 'WANT',
  chcielismy: 'WANT',
  want: 'WANT',
};
const NEGATION = 'nie';
const LINKING_WORDS = ['ale', 'a', 'lecz', 'bo', 'i'];
const SHOUTED = /^[^\p{Ll}]*\p{Lu}{4}[^\p{Ll}]*$/u;
const ALL_SMALL = /^[^\p{Lu}]+$/u;
const SHORTEST_STEM = 4;
const ENDINGS = ['', ...'aeimouy', 'ce', 'em', 'ia', 'ie', 'iu', 'ka', 'om', 'ow'];
const EXPENSES_TO_LEARN_FROM = 5;

@Injectable({ providedIn: 'root' })
export class ExpenseTextService {
  private readonly financeService = inject(FinanceService);
  private readonly operationDraftService = inject(OperationDraftService);
  private readonly clockService = inject(ClockService);

  understand(text: string, writtenOn = this.clockService.today()): UnderstoodExpense {
    const read = this.read(text, writtenOn);
    const shop = this.takeNamed(read.rest, this.shopNames());
    const kind = this.bestMatch(shop.rest, this.kindNames());
    const titleWords = kind?.exact ? this.without(shop.rest, kind.place) : shop.rest;
    const title = this.titleOf(titleWords);
    const learned =
      kind?.value ??
      this.learnedFromTitle(title) ??
      this.usualChoiceFor(titleWords) ??
      this.learnedFromShop(shop.value);
    return {
      amount: read.amount ?? '',
      date: read.date ?? writtenOn,
      title,
      shop: shop.value ?? '',
      fromId: read.fromId ?? this.operationDraftService.empty('EXPENSE').fromId,
      kindId: learned?.kindId ?? '',
      purpose: read.purpose ?? learned?.purpose ?? '',
    };
  }

  writtenIn(text: string, writtenOn = this.clockService.today()): Partial<UnderstoodExpense> {
    const { amount, date, fromId, purpose } = this.read(text, writtenOn);
    return {
      ...(amount && { amount }),
      ...(date && { date }),
      ...(fromId && { fromId }),
      ...(purpose && { purpose }),
    };
  }

  describingWordsOf(text: string): readonly string[] {
    return this.read(text, this.clockService.today()).rest.map((word) => word.plain);
  }

  plainWordsOf(text: string): readonly string[] {
    return this.wordsOf(text).map((word) => word.plain);
  }

  private read(text: string, writtenOn: string): ReadText {
    const amount = this.takeAmount(this.wordsOf(text));
    const date = this.takeDate(amount.rest, writtenOn);
    const account = this.takeNamed(date.rest, this.accountNames());
    const purpose = this.takePurpose(account.rest);
    return {
      amount: amount.value,
      date: date.value,
      fromId: account.value,
      purpose: purpose.value,
      rest: purpose.rest,
    };
  }

  private wordsOf(text: string): readonly Word[] {
    return text
      .split(/\s+/)
      .map((part) => part.replace(/^[.,;:!?]+|[.,;:!?]+$/g, ''))
      .filter(Boolean)
      .map((written) => ({ written, plain: this.plainOf(written) }));
  }

  private plainOf(text: string): string {
    return text
      .trim()
      .toLowerCase()
      .replaceAll('ł', 'l')
      .normalize('NFD')
      .replace(/\p{Diacritic}/gu, '');
  }

  private takeAmount(words: readonly Word[]): Found<string> {
    const priced = words.flatMap((_, index) => this.pricedAt(words, index));
    const numbers = words.flatMap(({ plain }, index) =>
      WHOLE_OR_WITH_GROSZE.test(plain) ? [{ start: index, length: 1, amount: plain }] : [],
    );
    const [chosen, ...others] = priced.length > 0 ? priced : numbers;
    const unsure =
      !chosen ||
      others.length > 0 ||
      numbers.some((number) => number.start === chosen.start - 1) ||
      GROSZE_WORDS.includes(words[chosen.start + chosen.length]?.plain);
    return unsure
      ? { value: undefined, rest: words }
      : { value: chosen.amount, rest: this.without(words, chosen) };
  }

  private pricedAt(
    words: readonly Word[],
    index: number,
  ): readonly (Place & { readonly amount: string })[] {
    const { plain } = words[index];
    const joined = WITH_CURRENCY.exec(plain);
    const separate =
      WHOLE_OR_WITH_GROSZE.test(plain) && CURRENCY_WORDS.includes(words[index + 1]?.plain);
    if (!joined && !separate) {
      return [];
    }
    const amount = joined ? joined[1] : plain;
    const length = joined ? 1 : 2;
    const grosze = words[index + length]?.plain;
    const withGrosze =
      /^\d+$/.test(amount) &&
      GROSZE.test(grosze ?? '') &&
      GROSZE_WORDS.includes(words[index + length + 1]?.plain);
    return withGrosze
      ? [{ start: index, length: length + 2, amount: `${amount},${grosze.padStart(2, '0')}` }]
      : [{ start: index, length, amount }];
  }

  private takeDate(words: readonly Word[], writtenOn: string): Found<string> {
    const index = words.findIndex(({ plain }) => Object.hasOwn(DAYS_AGO, plain));
    return index < 0
      ? { value: undefined, rest: words }
      : {
          value: this.dateBefore(writtenOn, DAYS_AGO[words[index].plain]),
          rest: this.without(words, { start: index, length: 1 }),
        };
  }

  private takePurpose(words: readonly Word[]): Found<ExpensePurpose> {
    const places = words.flatMap(({ plain }, index) =>
      Object.hasOwn(PURPOSE_WORDS, plain) ? [index] : [],
    );
    const [purpose, ...others] = places.map((index) => this.purposeAt(words, index));
    if (!purpose || others.some((other) => other !== purpose)) {
      return { value: undefined, rest: words };
    }
    const used = places.flatMap((index) => this.purposePhraseAt(words, index));
    return { value: purpose, rest: words.filter((_, index) => !used.includes(index)) };
  }

  private purposeAt(words: readonly Word[], index: number): ExpensePurpose {
    const purpose = PURPOSE_WORDS[words[index].plain];
    if (words[index - 1]?.plain !== NEGATION) {
      return purpose;
    }
    return purpose === 'MUST' ? 'WANT' : 'MUST';
  }

  private purposePhraseAt(words: readonly Word[], index: number): readonly number[] {
    const start = words[index - 1]?.plain === NEGATION ? index - 1 : index;
    const linked = LINKING_WORDS.includes(words[start - 1]?.plain);
    const first = linked ? start - 1 : start;
    return Array.from({ length: index - first + 1 }, (_, offset) => first + offset);
  }

  private titleOf(words: readonly Word[]): string {
    const written = words.map((word) => word.written).join(' ');
    const title = SHOUTED.test(written) ? written.toLowerCase() : written;
    const [first = ''] = title.split(' ');
    return ALL_SMALL.test(first) ? title.charAt(0).toUpperCase() + title.slice(1) : title;
  }

  private dateBefore(day: string, days: number): string {
    const date = new Date(`${day}T00:00:00Z`);
    date.setUTCDate(date.getUTCDate() - days);
    return date.toISOString().slice(0, 10);
  }

  private takeNamed<T>(words: readonly Word[], names: readonly Named<T>[]): Found<T> {
    const best = this.bestMatch(words, names);
    return best
      ? { value: best.value, rest: this.without(words, best.place) }
      : { value: undefined, rest: words };
  }

  private bestMatch<T>(words: readonly Word[], names: readonly Named<T>[]): Match<T> | undefined {
    const [best] = this.matchesOf(words, names).sort(
      (first, second) =>
        second.place.length - first.place.length || Number(second.exact) - Number(first.exact),
    );
    return best;
  }

  private matchesOf<T>(words: readonly Word[], names: readonly Named<T>[]): Match<T>[] {
    return names.flatMap(({ name, value }) => {
      const nameWords = this.plainWordsOf(name);
      const length = nameWords.length;
      return words.flatMap((_, start) => {
        const exact = nameWords.every((word, offset) => words[start + offset]?.plain === word);
        const matches = this.matchesAt(words, start, nameWords);
        return matches ? [{ value, place: { start, length }, exact }] : [];
      });
    });
  }

  private matchesAt(words: readonly Word[], start: number, name: readonly string[]): boolean {
    return (
      name.length > 0 &&
      name.every((nameWord, offset) => this.sameWord(words[start + offset]?.plain, nameWord))
    );
  }

  private sameWord(word: string | undefined, nameWord: string): boolean {
    if (!word || word === nameWord) {
      return word === nameWord;
    }
    const different = [...nameWord].findIndex((letter, index) => letter !== word[index]);
    const stem = different < 0 ? nameWord.length : different;
    const endings = [word.slice(stem), nameWord.slice(stem)];
    return stem >= SHORTEST_STEM && endings.every((ending) => ENDINGS.includes(ending));
  }

  private without(words: readonly Word[], { start, length }: Place): readonly Word[] {
    const first = PREPOSITIONS.includes(words[start - 1]?.plain) ? start - 1 : start;
    return [...words.slice(0, first), ...words.slice(start + length)];
  }

  private accountNames(): readonly Named<string>[] {
    return this.financeService.activeAccounts().map(({ id, name }) => ({ name, value: id }));
  }

  private shopNames(): readonly Named<string>[] {
    return [...this.financeService.shops(), ...WELL_KNOWN_SHOPS].map((name) => ({
      name,
      value: name,
    }));
  }

  private kindNames(): readonly Named<KindChoice>[] {
    return this.financeService
      .activeKinds()
      .map(({ id, name, purpose }) => ({ name, value: { kindId: id, purpose } }));
  }

  private usualChoiceFor(words: readonly Word[]): KindChoice | undefined {
    const purchases = Object.entries(EVERYDAY_PURCHASES).flatMap(([icon, names]) =>
      names.map((name) => ({ name, value: icon })),
    );
    const icons = new Set(this.matchesOf(words, purchases).map(({ value }) => value));
    const kinds = this.financeService.activeKinds().filter(({ icon }) => icons.has(icon));
    return icons.size === 1 && kinds.length === 1
      ? { kindId: kinds[0].id, purpose: kinds[0].purpose }
      : undefined;
  }

  private learnedFromTitle(title: string): KindChoice | undefined {
    const plain = this.plainOf(title);
    const operations = plain ? this.financeService.operations() : [];
    const parts = operations.flatMap((operation) => {
      const sameTitle = this.plainOf(operation.title) === plain;
      return operation.parts.filter((part) => sameTitle || this.plainOf(part.name) === plain);
    });
    return this.commonChoiceOf(parts);
  }

  private learnedFromShop(shop: string | undefined): KindChoice | undefined {
    const operations = shop ? this.financeService.operations() : [];
    const parts = operations
      .filter((operation) => operation.shop === shop)
      .flatMap((operation) => operation.parts);
    return this.commonChoiceOf(parts);
  }

  private commonChoiceOf(parts: readonly ExpensePart[]): KindChoice | undefined {
    const [latest, ...earlier] = parts.slice(0, EXPENSES_TO_LEARN_FROM);
    const kind = this.financeService.activeKinds().find(({ id }) => id === latest?.kindId);
    if (!kind || earlier.some((part) => part.kindId !== kind.id)) {
      return undefined;
    }
    const samePurpose = earlier.every((part) => part.purpose === latest.purpose);
    return { kindId: kind.id, purpose: samePurpose ? latest.purpose : kind.purpose };
  }
}
