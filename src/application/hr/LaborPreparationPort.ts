export interface LaborPreparationStatus {
  calculosLegaisAtivos: boolean;
  envioEsocialAtivo: boolean;
  funcionariosAtivos: number;
  preRequisitos: string[];
  observacao: string;
}

export interface LaborPreparationPort {
  status(signal: AbortSignal): Promise<LaborPreparationStatus>;
  exportPayroll(folhaId: number, confirmacao: string): Promise<Blob>;
}
