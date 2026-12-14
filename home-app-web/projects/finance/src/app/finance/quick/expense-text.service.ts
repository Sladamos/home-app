import { Injectable, inject } from '@angular/core';
import { ClockService } from '@home-app/shell';
import { ExpensePart, ExpensePurpose } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { OperationDraftService } from '../dialog/operation-draft.service';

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
  musialem: 'MUST',
  musialam: 'MUST',
  must: 'MUST',
  chce: 'WANT',
  chcialem: 'WANT',
  chcialam: 'WANT',
  want: 'WANT',
};
const SHORTEST_STEM = 4;
const ENDINGS = ['', ...'aeimouy', 'ce', 'em', 'ia', 'ie', 'iu', 'ka', 'om', 'ow'];
const EXPENSES_TO_LEARN_FROM = 5;

@Injectable({ providedIn: 'root' })
export class ExpenseTextService {
  private readonly financeService = inject(FinanceService);
  private readonly operationDraftService = inject(OperationDraftService);
  private readonly clockService = inject(ClockService);

  understand(text: string): UnderstoodExpense {
    const read = this.read(text);
    const shop = this.takeNamed(read.rest, this.shopNames());
    const kind = this.takeNamed(shop.rest, this.kindNames());
    const title = kind.rest.map((word) => word.written).join(' ');
    const learned = kind.value ?? this.learnedFromTitle(title) ?? this.learnedFromShop(shop.value);
    return {
      amount: read.amount ?? '',
      date: read.date ?? this.clockService.today(),
      title,
      shop: shop.value ?? '',
      fromId: read.fromId ?? this.operationDraftService.empty('EXPENSE').fromId,
      kindId: learned?.kindId ?? '',
      purpose: read.purpose ?? learned?.purpose ?? '',
    };
  }

  writtenIn(text: string): Partial<UnderstoodExpense> {
    const { amount, date, fromId, purpose } = this.read(text);
    return {
      ...(amount && { amount }),
      ...(date && { date }),
      ...(fromId && { fromId }),
      ...(purpose && { purpose }),
    };
  }

  describingWordsOf(text: string): readonly string[] {
    return this.read(text).rest.map((word) => word.plain);
  }

  plainWordsOf(text: string): readonly string[] {
    return this.wordsOf(text).map((word) => word.plain);
  }

  private read(text: string): ReadText {
    const amount = this.takeAmount(this.wordsOf(text));
    const date = this.takeDate(amount.rest);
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

  private takeDate(words: readonly Word[]): Found<string> {
    const index = words.findIndex(({ plain }) => Object.hasOwn(DAYS_AGO, plain));
    return index < 0
      ? { value: undefined, rest: words }
      : {
          value: this.dateBefore(DAYS_AGO[words[index].plain]),
          rest: this.without(words, { start: index, length: 1 }),
        };
  }

  private takePurpose(words: readonly Word[]): Found<ExpensePurpose> {
    const places = words.flatMap(({ plain }, index) =>
      Object.hasOwn(PURPOSE_WORDS, plain) ? [index] : [],
    );
    return places.length === 1
      ? {
          value: PURPOSE_WORDS[words[places[0]].plain],
          rest: this.without(words, { start: places[0], length: 1 }),
        }
      : { value: undefined, rest: words };
  }

  private dateBefore(days: number): string {
    const date = new Date(`${this.clockService.today()}T00:00:00Z`);
    date.setUTCDate(date.getUTCDate() - days);
    return date.toISOString().slice(0, 10);
  }

  private takeNamed<T>(words: readonly Word[], names: readonly Named<T>[]): Found<T> {
    const matches = names.flatMap(({ name, value }) => {
      const nameWords = this.wordsOf(name).map((word) => word.plain);
      const start = words.findIndex((_, index) => this.matchesAt(words, index, nameWords));
      const length = nameWords.length;
      const exact = nameWords.every((word, offset) => words[start + offset]?.plain === word);
      return start < 0 ? [] : [{ value, start, length, exact }];
    });
    const [best] = matches.sort(
      (first, second) => second.length - first.length || Number(second.exact) - Number(first.exact),
    );
    return best
      ? { value: best.value, rest: this.without(words, best) }
      : { value: undefined, rest: words };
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
