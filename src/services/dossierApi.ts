import type { DossierPort } from '../application/hr/DossierPort';
import { requestApi } from './http';

const base = '/v1/workspace/rh';

export const dossierApi: DossierPort = {
  list: ({ mode, page, employee, archived }, signal) => {
    const params = new URLSearchParams({ page: String(page), size: '25' });
    if (employee) params.set('funcionarioId', employee);
    if (mode === 'documentos') params.set('incluirArquivados', String(archived));
    return requestApi(`${base}/${mode}?${params}`, { signal }, 45000);
  },
  employees: (signal) => requestApi(`${base}/opcoes/funcionarios`, { signal }, 45000),
  upload: (input) => {
    const body = new FormData();
    body.append('funcionarioId', input.funcionarioId);
    body.append('titulo', input.titulo);
    body.append('categoria', input.categoria);
    body.append('arquivo', input.arquivo);
    if (input.dataValidade) body.append('dataValidade', input.dataValidade);
    if (input.documentoAnteriorId !== undefined) body.append('documentoAnteriorId', String(input.documentoAnteriorId));
    return requestApi(`${base}/documentos`, { method: 'POST', body }, 45000);
  },
  download: (id) => requestApi(`${base}/documentos/${id}/arquivo`, {}, 45000, 'blob'),
  archive: (id, arquivado, versao) => requestApi(`${base}/documentos/${id}/arquivo-status`, {
    method: 'PATCH', body: JSON.stringify({ arquivado, versao }),
  }, 45000),
};
