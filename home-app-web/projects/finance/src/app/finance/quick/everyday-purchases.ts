export const EVERYDAY_PURCHASES: Readonly<Record<string, readonly string[]>> = {
  food: [
    ...['chleb', 'bułka', 'bułki', 'bułek', 'mleko', 'masło', 'ser', 'jajka', 'mięso', 'szynka'],
    ...['ryba', 'warzywa', 'owoce', 'jabłka', 'ziemniaki', 'makaron', 'musztarda', 'lody', 'loda'],
    ...['kebab', 'pizza', 'burger', 'hot dog', 'sushi', 'pierogi', 'obiad', 'śniadanie', 'kolacja'],
    ...['kawa', 'kawę', 'kawy', 'herbata', 'sok', 'ciasto', 'ciastka', 'czekolada', 'cukierki'],
  ],
  star: ['lego', 'klocki', 'piwo', 'piwa', 'wino', 'wina', 'kino', 'kina', 'gra', 'grę', 'gry'],
  wrench: ['dentysta', 'fryzjer', 'kosmetyczka', 'mechanik', 'hydraulik', 'elektryk', 'krawiec'],
  shirt: [
    ...['sukienka', 'spódnica', 'spodnie', 'bluza', 'bluzka', 'koszula', 'koszulka', 'sweter'],
    ...['kurtka', 'płaszcz', 'czapka', 'szalik', 'rękawiczki', 'skarpetki', 'bielizna'],
    ...['buty', 'butów', 'ubrania', 'ubranie'],
  ],
  bus: [
    ...['taxi', 'taksówka', 'paliwo', 'benzyna', 'tankowanie', 'parking', 'autobus', 'tramwaj'],
    ...['pociąg', 'bilet miesięczny'],
  ],
  health: [
    ...['leki', 'leków', 'lek', 'lekarstwa', 'tabletki', 'syrop', 'witaminy', 'antybiotyk'],
    ...['apteka', 'plastry'],
  ],
  receipt: ['czynsz', 'prąd', 'internet', 'abonament'],
};
