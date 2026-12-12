import type { ModelHistoryPort } from '../application/bim/ModelHistoryPort';
import { requestApi } from './http';

export const modelHistoryApi: ModelHistoryPort = {
  savedModel: (modelId, signal) => requestApi(`/v1/workspace/modelador/modelos/${modelId}`, { signal }, 45000),
  revision: (modelId, number, signal) => requestApi(`/v1/workspace/modelador/modelos/${modelId}/revisoes/${number}`, { signal }),
};
