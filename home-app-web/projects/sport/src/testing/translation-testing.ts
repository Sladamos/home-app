import { translationTestingWith } from '@home-app/shell/testing';
import en from '../../public/i18n/en.json';
import pl from '../../public/i18n/pl.json';

export const translationTesting = translationTestingWith(pl, en);
