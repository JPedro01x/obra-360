export interface IntegrationStatus {
  armazenamento: string;
  iaConfigurada: boolean;
  emailConfigurado: boolean;
  googleConfigurado: boolean;
  sefazConfigurada: boolean;
}

export type MessagingSummary = { habilitada: boolean; pendentesPublicacao: number; aguardandoProcessamento: number; processados: number; falhasConsumo: number; atrasados: number; requerAtencao: boolean };
export type MessagingFailure = { id: number; eventoId: string | null; criadoEm: string; tipoErro: string; resolvidoEm: string | null };
export type MessagingFailurePage = { items: MessagingFailure[]; total: number; page: number; size: number };
export interface IntegrationsPort {
  status(): Promise<IntegrationStatus>;
  ask(question: string, consent: boolean): Promise<{ resposta: string }>;
  queryFiscal(key: string): Promise<Record<string, string>>;
  messagingStatus(signal: AbortSignal): Promise<MessagingSummary>;
  messagingFailures(page: number, size: number, signal: AbortSignal): Promise<MessagingFailurePage>;
  replayMessagingFailure(failureId: number): Promise<unknown>;
}
