import { similarPublisherOf } from './publisher-match';

const HARPER = { name: 'HarperCollins', books: 12 };
const HARPER_SPACED = { name: 'Harper Collins', books: 1 };
const ALBATROS = { name: 'Albatros', books: 7 };

describe('similarPublisherOf', () => {
  it('points a rare spelling to the common one when only spaces, dashes or letter case differ', () => {
    const all = [HARPER, HARPER_SPACED, { name: 'harper-collins', books: 2 }, ALBATROS];

    expect(similarPublisherOf(HARPER_SPACED, all)?.name).toBe('HarperCollins');
    expect(similarPublisherOf(all[2], all)?.name).toBe('HarperCollins');
    expect(similarPublisherOf(HARPER, all)).toBeUndefined();
  });

  it('notices a small typo', () => {
    const typo = { name: 'Albatross', books: 1 };

    expect(similarPublisherOf(typo, [ALBATROS, typo])?.name).toBe('Albatros');
  });

  it('marks only one of two equally used spellings', () => {
    const first = { name: 'Harper Collins', books: 3 };
    const second = { name: 'HarperCollins', books: 3 };
    const marked = [first, second].filter((publisher) =>
      similarPublisherOf(publisher, [first, second]),
    );

    expect(marked).toHaveLength(1);
  });

  it('leaves different publishers alone', () => {
    const znak = { name: 'Znak', books: 4 };

    expect(similarPublisherOf(znak, [znak, ALBATROS, HARPER])).toBeUndefined();
  });
});
