import { Node } from '@tiptap/core';
import { NodeSelection } from '@tiptap/pm/state';
import { BlockViewService } from './block-view.service';
import { PictureView } from './picture-view';

export const PICTURE = 'picture';

export interface PictureAddresses {
  readonly urlOf: (id: string) => string;
  readonly enlarge: (id: string) => void;
}

export function pictureWith(blockViewService: BlockViewService, addresses: PictureAddresses) {
  return Node.create({
    name: PICTURE,
    group: 'block',
    atom: true,
    draggable: true,
    addAttributes: () => ({ id: { default: '' }, share: { default: 100 } }),
    parseHTML: () => [
      {
        tag: 'figure[data-picture]',
        getAttrs: ({ dataset }) => ({
          id: dataset['picture'],
          share: Number(dataset['share']) || 100,
        }),
      },
    ],
    renderHTML: ({ node }) => {
      const { id, share } = node.attrs;
      return ['figure', { 'data-picture': id, 'data-share': share }];
    },
    addNodeView() {
      return ({ node, editor, getPos }) => {
        const view = blockViewService.create(PictureView);
        const { id, share } = node.attrs;
        view.setInput('url', addresses.urlOf(id));
        view.setInput('share', share);
        view.instance.enlarged.subscribe(() => addresses.enlarge(id));
        view.instance.chosen.subscribe(() => {
          const position = getPos();
          if (position !== undefined) {
            const selection = NodeSelection.create(editor.state.doc, position);
            editor.view.dispatch(editor.state.tr.setSelection(selection));
          }
        });
        view.instance.resized.subscribe((chosenShare) => {
          const position = getPos();
          if (position !== undefined) {
            const attributes = { id, share: chosenShare };
            editor.view.dispatch(editor.state.tr.setNodeMarkup(position, undefined, attributes));
          }
        });
        return {
          dom: view.location.nativeElement,
          update: (changed) => {
            if (changed.type !== node.type || changed.attrs['id'] !== id) {
              return false;
            }
            view.setInput('share', changed.attrs['share']);
            return true;
          },
          selectNode: () => view.setInput('selected', true),
          deselectNode: () => view.setInput('selected', false),
          stopEvent: ({ target, type }) =>
            type.startsWith('key') || !!(target as Element).closest('.picture-size'),
          ignoreMutation: () => true,
          destroy: () => view.destroy(),
        };
      };
    },
  });
}
