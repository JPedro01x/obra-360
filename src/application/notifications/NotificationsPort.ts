export interface NotificationPage {
  items: { id: number; mensagem: string; criadoEm: string; lidoEm: string | null }[];
  total: number;
  naoLidas: number;
}

export interface NotificationsPort {
  list(page: number, signal: AbortSignal): Promise<NotificationPage>;
  markRead(id: number): Promise<void>;
}
