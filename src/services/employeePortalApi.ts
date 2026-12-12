import type { EmployeePortalPort } from '../application/hr/EmployeePortalPort';
import { requestApi } from './http';

const base = '/v1/workspace/colaborador';

export const employeePortalApi: EmployeePortalPort = {
  profile: (signal) => requestApi(base, { signal }),
  payrolls: (signal) => requestApi(`${base}/folhas`, { signal }),
  attendance: (page, signal) => requestApi(`${base}/ponto?page=${page}`, { signal }),
  statement: (payrollId, signal) => requestApi(`${base}/folhas/${encodeURIComponent(payrollId)}`, { signal }),
};
