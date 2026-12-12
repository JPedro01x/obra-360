import type { DataQualityPort } from '../application/dataQuality/DataQualityPort';
import { requestApi } from './http';

export const dataQualityApi: DataQualityPort = {
  diagnose: (signal) => requestApi('/v1/workspace/dados/diagnostico', { signal }),
};
