const PICTURE_DATA = /^data:(image\/[a-z0-9+.-]+);base64,([a-z0-9+/]+={0,2})$/i;

export function pictureOfData(link: string): Blob | undefined {
  const parts = PICTURE_DATA.exec(link);
  if (!parts) {
    return undefined;
  }
  const [, type, encoded] = parts;
  if (encoded.length % 4 === 1) {
    return undefined;
  }
  const text = atob(encoded);
  const bytes = Uint8Array.from(text, (character) => character.charCodeAt(0));
  return new Blob([bytes], { type });
}
