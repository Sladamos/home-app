import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { PictureDataService } from './picture-data.service';

describe('PictureDataService', () => {
  const service = () => TestBed.inject(PictureDataService);

  it('turns a picture written into a link into a file', async () => {
    const picture = service().pictureOf('data:image/png;base64,iVBORw==');

    expect(picture?.type).toBe('image/png');
    expect(Array.from(new Uint8Array(await picture!.arrayBuffer()))).toEqual([137, 80, 78, 71]);
  });

  it('refuses text that is not a picture', () => {
    expect(service().pictureOf('data:text/plain;base64,aGk=')).toBeUndefined();
    expect(service().pictureOf('data:image/png;base64,abcde')).toBeUndefined();
    expect(service().pictureOf('kebab 32')).toBeUndefined();
  });

  it('knows web links', () => {
    expect(service().isWebLink('https://encrypted-tbn0.gstatic.com/images?q=a')).toBe(true);
    expect(service().isWebLink('http://x.pl/logo.png')).toBe(true);
    expect(service().isWebLink('file:///C:/logo.png')).toBe(false);
    expect(service().isWebLink('ftp://x.pl/a.png')).toBe(false);
  });
});
