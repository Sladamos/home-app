import { pictureOfData } from './picture-data';

describe('pictureOfData', () => {
  it('turns a pasted base64 picture into an image of its type', async () => {
    const picture = pictureOfData('data:image/png;base64,iVBORw0KGgo=');

    expect(picture?.type).toBe('image/png');
    const bytes = new Uint8Array(await picture!.arrayBuffer());
    expect(Array.from(bytes)).toEqual([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  });

  it('keeps a type with a plus sign', () => {
    expect(pictureOfData('data:image/svg+xml;base64,PHN2Zy8+')?.type).toBe('image/svg+xml');
  });

  it('refuses text that is not a base64 picture', () => {
    expect(pictureOfData('https://example.org/cover.jpg')).toBeUndefined();
    expect(pictureOfData('data:text/html;base64,PGI+')).toBeUndefined();
    expect(pictureOfData('data:image/png,plain')).toBeUndefined();
  });

  it('refuses broken base64', () => {
    expect(pictureOfData('data:image/png;base64,@@@')).toBeUndefined();
    expect(pictureOfData('data:image/png;base64,A')).toBeUndefined();
  });
});
