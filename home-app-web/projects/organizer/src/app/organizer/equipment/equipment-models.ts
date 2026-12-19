export interface EquipmentPhoto {
  readonly id: string;
  readonly url: string;
}

export interface DraftPhoto extends EquipmentPhoto {
  readonly content: Blob | null;
}

export interface EquipmentManual {
  readonly link: string;
  readonly fileName: string;
}

export interface ManualFile {
  readonly name: string;
  readonly content: Blob;
}

export interface DraftManualFile {
  readonly name: string;
  readonly content: Blob | null;
}

export interface EquipmentEntryContent {
  readonly day: string;
  readonly text: string;
}

export interface EquipmentEntry extends EquipmentEntryContent {
  readonly id: string;
}

export interface EquipmentFacts {
  readonly name: string;
  readonly model: string;
  readonly serialNumber: string;
  readonly description: string;
  readonly boughtOn: string;
}

export interface EquipmentPlan extends EquipmentFacts {
  readonly id: string;
  readonly manualLink: string;
}

export interface EquipmentChange {
  readonly plan: EquipmentPlan;
  readonly photo: DraftPhoto | null;
  readonly manualFile: DraftManualFile | null;
  readonly warrantyIds: readonly string[];
}

export interface Equipment extends EquipmentFacts {
  readonly id: string;
  readonly photo: EquipmentPhoto | null;
  readonly manual: EquipmentManual;
  readonly entries: readonly EquipmentEntry[];
}

export interface TrashedEquipment {
  readonly id: string;
  readonly name: string;
  readonly trashedOn: string;
  readonly purgedOn: string;
}
