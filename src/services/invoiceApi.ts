import type { InvoicePort } from '../application/invoices/InvoicePort';
import { requestApi } from './http';

const endpoint = '/v1/workspace/notas-fiscais';

export const invoiceApi: InvoicePort = {
  list: (page, query, signal) => requestApi(`${endpoint}?page=${page}&size=25&q=${encodeURIComponent(query)}`, { signal }),
  detail: (id) => requestApi(`${endpoint}/${id}`),
  create: (input) => requestApi(endpoint, { method: 'POST', body: JSON.stringify(input) }),
  registerStock: (id) => requestApi(`${endpoint}/${id}/registrar-entrada`, { method: 'POST' }),
  cancel: (id, justificativa) => requestApi(`${endpoint}/${id}/cancelar`, {
    method: 'POST', body: JSON.stringify({ justificativa }),
  }),
  options: (resource, search, signal) => requestApi(
    `/v1/workspace/opcoes/${resource}?q=${encodeURIComponent(search)}`, { signal },
  ),
};
