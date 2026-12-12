import type { DocumentManagerPort } from '../application/documents/DocumentManagerPort';
import { api } from './api';

export const documentManagerApi: DocumentManagerPort = {
  getByProjectId: (projectId) => api.documents.getByProjectId(projectId),
  upload: (document) => api.documents.upload(document),
  approve: (documentId) => api.documents.approve(documentId),
};
