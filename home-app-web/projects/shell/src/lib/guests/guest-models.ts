export interface ModuleNamesView {
  readonly pl: string;
  readonly en: string;
}

export interface ShareableModuleView {
  readonly id: string;
  readonly names: ModuleNamesView;
}

export interface GuestView {
  readonly id: string;
  readonly name: string;
  readonly blocked: boolean;
  readonly modules: readonly string[];
}

export interface GuestsView {
  readonly available: boolean;
  readonly hostName: string | null;
  readonly modules: readonly ShareableModuleView[];
  readonly guests: readonly GuestView[];
}

export interface GuestCodeView {
  readonly code: string;
}

export type HostState = 'NONE' | 'CONNECTED' | 'UNREACHABLE';

export interface HostView {
  readonly state: HostState;
  readonly hostName: string | null;
}

export interface ShownCode {
  readonly guestName: string;
  readonly code: string;
}
