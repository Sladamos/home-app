import { Injectable } from '@angular/core';

const PICTURE_DATA = /^data:(image\/[a-z0-9+.-]+);base64,([a-z0-9+/]+={0,2})$/i;
const WEB_LINK = /^https?:\/\/\S+$/i;

@Injectable({ providedIn: 'root' })
export class PictureDataService {
  isWebLink(text: string): boolean {
    return WEB_LINK.test(text);
  }

  pictureOf(text: string): Blob | undefined {
    const parts = PICTURE_DATA.exec(text);
    if (!parts) {
      return undefined;
    }
    const [, type, encoded] = parts;
    if (encoded.length % 4 === 1) {
      return undefined;
    }
    const decoded = atob(encoded);
    const bytes = Uint8Array.from(decoded, (character) => character.charCodeAt(0));
    return new Blob([bytes], { type });
  }
}
