import { Warranty } from './warranty-models';

export function warrantyOf(
  name: string,
  validUntil: string,
  change: Partial<Warranty> = {},
): Warranty {
  return {
    id: name,
    name,
    shop: '',
    description: '',
    boughtOn: '',
    validUntil,
    reminder: null,
    equipmentId: '',
    proofs: [],
    ...change,
  };
}
