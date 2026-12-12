import type { NotificationsPort } from '../application/notifications/NotificationsPort';
import { requestApi } from './http';

export const notificationsApi: NotificationsPort = {
  list: (page, signal) => requestApi(`/v1/workspace/notificacoes?page=${page}`, { signal }),
  markRead: (id) => requestApi(`/v1/workspace/notificacoes/${id}/ler`, { method: 'POST' }),
};
