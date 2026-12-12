import type { ModelDraft, SavedModel } from '../../domain/bim/modelGeometry';
import type { SavedPlanReference } from '../../domain/bim/savedPlanReference';

export type ModelRevision = ModelDraft & {
  numero: number;
  motivo: string;
  criadoEm: string;
  referencia?: SavedPlanReference | null;
};

export interface ModelHistoryPort {
  savedModel(modelId: number, signal: AbortSignal): Promise<SavedModel>;
  revision(modelId: number, number: number, signal: AbortSignal): Promise<ModelRevision>;
}
