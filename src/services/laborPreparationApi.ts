import type { LaborPreparationPort } from '../application/hr/LaborPreparationPort';
import { requestApi } from './http';

const base = '/v1/workspace/rh/trabalhista';

export const laborPreparationApi: LaborPreparationPort = {
  status: (signal) => requestApi(`${base}/preparacao`, { signal }),
  exportPayroll: (folhaId, confirmacao) => requestApi(`${base}/exportar-folha`, {
    method: 'POST',
    body: JSON.stringify({ folhaId, confirmacao }),
  }, 30000, 'blob'),
};
