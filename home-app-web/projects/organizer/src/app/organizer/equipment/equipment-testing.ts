import { Equipment } from './equipment-models';

export function equipmentOf(name: string, change: Partial<Equipment> = {}): Equipment {
  return {
    id: name,
    name,
    model: '',
    serialNumber: '',
    description: '',
    boughtOn: '',
    photo: null,
    manual: { link: '', fileName: '' },
    entries: [],
    ...change,
  };
}
