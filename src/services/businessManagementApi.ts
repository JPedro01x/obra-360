import type { BusinessManagementPort } from '../application/management/BusinessManagementPort';
import { requestApi } from './http';

const base = '/v1/workspace/gestao';

export const businessManagementApi: BusinessManagementPort = {
  records: (view, project, page, signal) => requestApi(
    `${base}/registros/${view}?projetoObraId=${project}&page=${page}`, { signal },
  ),
  summary: (project, signal) => requestApi(`${base}/resumo/${project}`, { signal }),
  options: (source, query, project, signal) => requestApi(
    `/v1/workspace/opcoes/${source}?q=${encodeURIComponent(query)}${project ? `&projetoObraId=${project}` : ''}`, { signal },
  ),
  createOrder: (input) => requestApi(`${base}/pedidos`, { method: 'POST', body: JSON.stringify(input) }),
  order: (id, signal) => requestApi(`${base}/pedidos/${id}`, { signal }),
  changeOrder: (id, action, values) => requestApi(`${base}/pedidos/${id}/${action}`, {
    method: 'POST', body: JSON.stringify(values),
  }),
  importBankCsv: (projetoObraId, conta, linhas) => requestApi(`${base}/extrato/importar`, {
    method: 'POST', body: JSON.stringify({ projetoObraId, conta, linhas }),
  }),
};
