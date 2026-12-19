import { InputRule, Node, NodeViewRenderer } from '@tiptap/core';
import { TextSelection } from '@tiptap/pm/state';
import { BlockViewService } from './block-view.service';
import { FinishedFormula, FormulaView } from './formula-view';

export const FORMULA_BLOCK = 'formulaBlock';
export const FORMULA_INLINE = 'formulaInline';

const formulaAttributes = () => ({ latex: { default: '' } });

function formulaViewWith(blockViewService: BlockViewService, display: boolean): NodeViewRenderer {
  return ({ node, editor, getPos }) => {
    const view = blockViewService.create(FormulaView);
    view.setInput('display', display);
    view.setInput('latex', node.attrs['latex']);

    const store = ({ latex, byKey }: FinishedFormula) => {
      const position = getPos();
      const current = position === undefined ? null : editor.state.doc.nodeAt(position);
      if (position === undefined || !current) {
        return;
      }
      const transaction = editor.state.tr;
      if (!latex) {
        transaction.delete(position, position + current.nodeSize);
      } else if (latex !== current.attrs['latex']) {
        transaction.setNodeMarkup(position, undefined, { latex });
      }
      if (byKey) {
        const after = Math.min(
          position + (latex ? current.nodeSize : 0),
          transaction.doc.content.size,
        );
        transaction.setSelection(TextSelection.near(transaction.doc.resolve(after), 1));
      }
      editor.view.dispatch(transaction);
      if (byKey) {
        editor.view.focus();
      }
    };
    view.instance.finished.subscribe(store);
    if (!node.attrs['latex'] && editor.isEditable) {
      view.instance.edit();
    }

    return {
      dom: view.location.nativeElement,
      update: (changed) => {
        if (changed.type !== node.type) {
          return false;
        }
        view.setInput('latex', changed.attrs['latex']);
        return true;
      },
      stopEvent: () => view.instance.editing(),
      ignoreMutation: () => true,
      destroy: () => view.destroy(),
    };
  };
}

export function formulaBlockWith(blockViewService: BlockViewService) {
  return Node.create({
    name: FORMULA_BLOCK,
    group: 'block',
    atom: true,
    addAttributes: formulaAttributes,
    parseHTML: () => [
      { tag: 'div[data-latex]', getAttrs: ({ dataset }) => ({ latex: dataset['latex'] }) },
    ],
    renderHTML: ({ node }) => ['div', { 'data-latex': node.attrs['latex'] }],
    renderText: ({ node }) => `$$${node.attrs['latex']}$$`,
    addNodeView: () => formulaViewWith(blockViewService, true),
    addInputRules() {
      const { type } = this;
      const handler: InputRule['handler'] = ({ state, range }) => {
        const start = state.doc.resolve(range.from);
        const paragraph = state.schema.nodes['paragraph'];
        state.tr.replaceWith(start.before(), start.after(), [type.create(), paragraph.create()]);
      };
      return [new InputRule({ find: /^\$\$$/, handler })];
    },
  });
}

export function formulaInlineWith(blockViewService: BlockViewService) {
  return Node.create({
    name: FORMULA_INLINE,
    group: 'inline',
    inline: true,
    atom: true,
    addAttributes: formulaAttributes,
    parseHTML: () => [
      { tag: 'span[data-latex]', getAttrs: ({ dataset }) => ({ latex: dataset['latex'] }) },
    ],
    renderHTML: ({ node }) => ['span', { 'data-latex': node.attrs['latex'] }],
    renderText: ({ node }) => `$${node.attrs['latex']}$`,
    addNodeView: () => formulaViewWith(blockViewService, false),
    addInputRules() {
      const { type } = this;
      const handler: InputRule['handler'] = ({ state, range, match }) => {
        const start = range.from + match[0].indexOf('$');
        state.tr.replaceWith(start, range.to, type.create({ latex: match[1] }));
      };
      return [new InputRule({ find: /(?:^|[\s(])\$([^$\s](?:[^$]*[^$\s])?)\$$/, handler })];
    },
  });
}
