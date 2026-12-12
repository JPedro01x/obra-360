import { anchor, type ModelDocument, type ModelElement } from './modelGeometry';

export type PlanChange = 'added' | 'removed' | 'modified';

function changed(
  before: ModelElement,
  after: ModelElement,
  bank: ModelDocument,
  draft: ModelDocument,
) {
  const keys = new Set([...Object.keys(before), ...Object.keys(after)]) as Set<keyof ModelElement>;
  return (
    [...keys].some((key) => key !== 'malhaIfc' && (before[key] ?? null) !== (after[key] ?? null)) ||
    (before.tipo === 'MALHA_IFC' && after.tipo === 'MALHA_IFC' &&
      (before.malhaIfc?.positionsBase64 !== after.malhaIfc?.positionsBase64 ||
        before.malhaIfc?.indicesBase64 !== after.malhaIfc?.indicesBase64 ||
        JSON.stringify(before.malhaIfc?.plantaXZ) !== JSON.stringify(after.malhaIfc?.plantaXZ) ||
        before.malhaIfc?.sourceType !== after.malhaIfc?.sourceType ||
        before.malhaIfc?.sourceGlobalId !== after.malhaIfc?.sourceGlobalId ||
        before.malhaIfc?.sourceExpressId !== after.malhaIfc?.sourceExpressId ||
        before.malhaIfc?.sourceName !== after.malhaIfc?.sourceName)) ||
    JSON.stringify(anchor(before, bank.elementos)) !==
      JSON.stringify(anchor(after, draft.elementos))
  );
}
export function changesOnFloor(bank: ModelDocument | undefined, draft: ModelDocument, floorId: string) {
  const before = new Map<string, PlanChange>();
  const after = new Map<string, PlanChange>();
  const counts = { added: 0, removed: 0, modified: 0 };
  if (!bank) return { before, after, counts };
  const from = new Map(
    bank.elementos
      .filter((element) => element.pavimentoId === floorId)
      .map((element) => [element.id, element]),
  );
  const to = new Map(
    draft.elementos
      .filter((element) => element.pavimentoId === floorId)
      .map((element) => [element.id, element]),
  );
  for (const [id, element] of from) {
    const next = to.get(id);
    if (!next) {
      before.set(id, 'removed');
      counts.removed++;
    } else if (changed(element, next, bank, draft)) {
      before.set(id, 'modified');
      after.set(id, 'modified');
      counts.modified++;
    }
  }
  for (const id of to.keys()) {
    if (from.has(id)) continue;
    after.set(id, 'added');
    counts.added++;
  }
  return { before, after, counts };
}
