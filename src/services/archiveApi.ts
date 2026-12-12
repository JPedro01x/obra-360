import type { ArchivePort } from '../application/archive/ArchivePort';
import { requestApi } from './http';

const path = (category: string) => `/v1/workspace/arquivados/${encodeURIComponent(category)}`;

export const archiveApi: ArchivePort = {
  list: (category, page, signal) => requestApi(`${path(category)}?page=${page}`, { signal }),
  restore: (category, id) => requestApi(`${path(category)}/${id}/restaurar`, { method: 'POST' }),
  permanentlyDelete: (category, id, nome) => requestApi(`${path(category)}/${id}`, {
    method: 'DELETE', body: JSON.stringify({ nome }),
  }),
};
