export type PrivateDocument = {
  id: number;
  funcionarioId: number;
  titulo: string;
  categoria: string;
  nomeArquivo: string;
  numeroVersao: number;
  grupo: string;
  tamanho: number;
  sha256: string;
  dataValidade: string | null;
  arquivado: boolean;
  versao: number;
  criadoEm: string;
};
export type Snapshot = Record<string, string | number | null>;
export type History = {
  id: number;
  funcionarioId: number;
  responsavel: string;
  tipo: string;
  motivo: string;
  dataReferencia: string;
  registradoEm: string;
  camposAlterados: string[];
  anterior: Snapshot | null;
  atual: Snapshot;
};

export type DossierMode = 'documentos' | 'historico';
export type DossierFilter = {
  mode: DossierMode;
  page: number;
  employee: string;
  archived: boolean;
};

export type DossierUpload = {
  funcionarioId: string;
  arquivo: File;
  titulo: string;
  categoria: string;
  dataValidade?: string;
  documentoAnteriorId?: number;
};

export interface DossierPort {
  list(filter: DossierFilter, signal: AbortSignal): Promise<{ items: PrivateDocument[] | History[]; total: number }>;
  employees(signal: AbortSignal): Promise<{ id: number; nome: string }[]>;
  upload(input: DossierUpload): Promise<void>;
  download(id: number): Promise<Blob>;
  archive(id: number, arquivado: boolean, versao: number): Promise<void>;
}
