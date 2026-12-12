export type ArchivePage = { items: { id: number; nome: string }[]; hasNext: boolean };

export interface ArchivePort {
  list(category: string, page: number, signal: AbortSignal): Promise<ArchivePage>;
  restore(category: string, id: number): Promise<void>;
  permanentlyDelete(category: string, id: number, nome: string): Promise<void>;
}
