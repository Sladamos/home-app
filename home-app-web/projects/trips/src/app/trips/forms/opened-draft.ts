/** What a form showed when it was opened, and the newest version of the thing it changes. */
export interface OpenedDraft<D> {
  readonly draft: D;
  readonly version: number;
}
