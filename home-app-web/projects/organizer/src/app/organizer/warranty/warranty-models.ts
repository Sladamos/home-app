import { Interval } from '../data/organizer-models';

export type ProofKind = 'JPEG' | 'PDF';

export interface WarrantyProof {
  readonly id: string;
  readonly name: string;
  readonly kind: ProofKind;
  readonly url: string;
}

export interface DraftProof extends WarrantyProof {
  readonly content: Blob | null;
}

export interface WarrantyReminder {
  readonly before: Interval;
  readonly day: string;
}

export interface WarrantyPlan {
  readonly id: string;
  readonly name: string;
  readonly shop: string;
  readonly description: string;
  readonly boughtOn: string;
  readonly validUntil: string;
  readonly reminder: Interval | null;
  readonly equipmentId: string;
}

export interface Warranty extends Omit<WarrantyPlan, 'reminder'> {
  readonly reminder: WarrantyReminder | null;
  readonly proofs: readonly WarrantyProof[];
}

export interface TrashedWarranty {
  readonly id: string;
  readonly name: string;
  readonly trashedOn: string;
  readonly purgedOn: string;
}
