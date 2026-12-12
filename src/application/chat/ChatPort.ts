export interface ChatContact {
  id: number;
  nome: string;
  perfil: string;
}

export interface ChatMessage {
  id: number;
  remetenteId: number;
  destinatarioId: number;
  conteudo: string;
  lida: boolean;
  enviadaEm: string;
}

export interface ChatPort {
  contacts(signal: AbortSignal): Promise<ChatContact[]>;
  messages(userId: number, signal: AbortSignal): Promise<ChatMessage[]>;
  markRead(userId: number, signal?: AbortSignal): Promise<void>;
  send(userId: number, content: string): Promise<ChatMessage>;
}
