import {
  FlatBackupSummaryView,
  FlatPurchaseView,
  FlatRequirementView,
  FlatSharingView,
  FlatView,
  TrashedFlatView,
} from '../../api/flat';

export type Flat = FlatView;
export type FlatStatus = Flat['status'];
export type Amenity = Flat['amenities'][number];
export type Impression = keyof Flat['impressions'];
export type VisitAnswer = Flat['checks'][string];
export type Requirement = FlatRequirementView;
export type Criterion = Requirement['criterion'];
export type Purchase = FlatPurchaseView;
export type PurchaseStep = Purchase['doneSteps'][number];
export type Sharing = FlatSharingView;
export type TrashedFlat = TrashedFlatView;
export type BackupSummary = FlatBackupSummaryView;

export const FLAT_STATUSES: readonly FlatStatus[] = ['NEW', 'VISIT', 'SEEN', 'CHOSEN', 'REJECTED'];
export const AMENITIES: readonly Amenity[] = ['PETS', 'BALCONY', 'LIFT', 'WASHER', 'STORAGE'];
export const IMPRESSIONS: readonly Impression[] = ['bright', 'quiet', 'kitchen'];
export const VISIT_ANSWERS: readonly VisitAnswer[] = ['GOOD', 'WARNING', 'BAD'];
export const STARS = [1, 2, 3, 4, 5] as const;

export interface VisitGroup {
  readonly name: string;
  readonly questions: readonly string[];
}

export const VISIT_GROUPS: readonly VisitGroup[] = [
  {
    name: 'condition',
    questions: ['DAMP', 'WATER', 'WINDOWS', 'SOCKETS', 'HEATING', 'SIGNAL'],
  },
  { name: 'kitchenAndBathroom', questions: ['APPLIANCES', 'DRAINS', 'VENTILATION'] },
  { name: 'surroundings', questions: ['NOISE', 'NEIGHBOURS', 'SHOP', 'BIKE'] },
  { name: 'agreement', questions: ['PETS', 'NOTICE_PERIOD', 'DEPOSIT', 'METERS', 'LANDLORD'] },
];
export const VISIT_QUESTIONS = VISIT_GROUPS.flatMap(({ questions }) => questions);

export const PURCHASE_STEPS: readonly PurchaseStep[] = [
  'CREDIT_SCORE',
  'CONTRIBUTION',
  'LAND_REGISTER',
  'LEGAL_STATE',
  'INSPECTION',
  'PRELIMINARY_CONTRACT',
  'CREDIT_APPLICATION',
  'NOTARY',
  'HANDOVER',
];
