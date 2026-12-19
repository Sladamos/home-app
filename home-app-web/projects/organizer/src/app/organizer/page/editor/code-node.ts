import { CodeBlockLowlight } from '@tiptap/extension-code-block-lowlight';
import { common, createLowlight } from 'lowlight';
import { BlockViewService } from './block-view.service';
import { CodeHead, PLAIN_TEXT } from './code-head';

const SPACES_IN_TAB = 4;

export function codeBlockWith(blockViewService: BlockViewService) {
  return CodeBlockLowlight.extend({
    addNodeView() {
      return ({ node, editor, getPos }) => {
        const head = blockViewService.create(CodeHead);
        const { ownerDocument } = editor.options.element as HTMLElement;
        const code = ownerDocument.createElement('code');
        code.spellcheck = false;
        const text = ownerDocument.createElement('pre');
        text.append(code);
        const dom = ownerDocument.createElement('div');
        dom.className = 'code';
        dom.append(head.location.nativeElement, text);
        head.setInput('language', node.attrs['language'] ?? PLAIN_TEXT);
        head.setInput('content', () => code.textContent);
        head.instance.languageChosen.subscribe((language) => {
          const position = getPos();
          if (position !== undefined) {
            editor.view.dispatch(editor.state.tr.setNodeMarkup(position, undefined, { language }));
          }
        });
        return {
          dom,
          contentDOM: code,
          update: (changed) => {
            if (changed.type !== node.type) {
              return false;
            }
            head.setInput('language', changed.attrs['language'] ?? PLAIN_TEXT);
            return true;
          },
          stopEvent: ({ target }) => head.location.nativeElement.contains(target),
          ignoreMutation: ({ target }) => !code.contains(target),
          destroy: () => head.destroy(),
        };
      };
    },
  }).configure({
    lowlight: createLowlight(common),
    defaultLanguage: PLAIN_TEXT,
    enableTabIndentation: true,
    tabSize: SPACES_IN_TAB,
  });
}
