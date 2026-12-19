import { Node } from '@tiptap/core';
import { TextSelection } from '@tiptap/pm/state';
import { BlockViewService } from '../editor/block-view.service';
import { USUAL_DRAWING_HEIGHT } from './drawing-models';
import { DrawingView, FinishedDrawing } from './drawing-view';

export const DRAWING = 'drawing';

export function drawingWith(blockViewService: BlockViewService) {
  return Node.create({
    name: DRAWING,
    group: 'block',
    atom: true,
    addAttributes: () => ({ id: { default: '' }, height: { default: USUAL_DRAWING_HEIGHT } }),
    parseHTML: () => [
      {
        tag: 'figure[data-drawing]',
        getAttrs: ({ dataset }) => ({
          id: dataset['drawing'],
          height: Number(dataset['height']) || USUAL_DRAWING_HEIGHT,
        }),
      },
    ],
    renderHTML: ({ node }) => {
      const { id, height } = node.attrs;
      return ['figure', { 'data-drawing': id, 'data-height': height }];
    },
    addNodeView() {
      return ({ node, editor, getPos }) => {
        const view = blockViewService.create(DrawingView);
        const { id, height } = node.attrs;
        void view.instance.show({ id, height });

        const leave = ({ empty, byKey }: FinishedDrawing) => {
          const position = getPos();
          if (position === undefined) {
            return;
          }
          const transaction = editor.state.tr;
          if (empty) {
            transaction.delete(position, position + node.nodeSize);
          }
          if (byKey) {
            const end = position + (empty ? 0 : node.nodeSize);
            const after = Math.min(end, transaction.doc.content.size);
            transaction.setSelection(TextSelection.near(transaction.doc.resolve(after), 1));
          }
          editor.view.dispatch(transaction);
          if (byKey) {
            editor.view.focus();
          }
        };
        view.instance.finished.subscribe(leave);
        view.instance.changed.subscribe((drawing) => {
          const position = getPos();
          if (position !== undefined) {
            const attributes = { ...drawing };
            editor.view.dispatch(editor.state.tr.setNodeMarkup(position, undefined, attributes));
          }
        });
        if (!id && editor.isEditable) {
          view.instance.start();
        }

        return {
          dom: view.location.nativeElement,
          update: (changed) => {
            if (changed.type !== node.type) {
              return false;
            }
            const { id: shownId, height: shownHeight } = changed.attrs;
            void view.instance.show({ id: shownId, height: shownHeight });
            return true;
          },
          stopEvent: () => true,
          ignoreMutation: () => true,
          destroy: () => view.destroy(),
        };
      };
    },
  });
}
