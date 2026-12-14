export interface ConnectedPhone {
  readonly id: string;
  readonly name: string;
  readonly lastSeenAt: string;
  readonly disconnectsAt: string;
}

export interface PhonesView {
  readonly available: boolean;
  readonly phoneAppUrl: string;
  readonly phones: readonly ConnectedPhone[];
}

export interface StartedPhonePairing {
  readonly code: string;
  readonly expiresAt: string;
}

export interface WaitingPhone {
  readonly name: string;
  readonly number: string;
}

export interface PhonePairingView {
  readonly expiresAt: string;
  readonly expired: boolean;
  readonly waitingPhone: WaitingPhone | null;
}
