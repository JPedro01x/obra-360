export type Diagnosis = {
  geradoEm: string;
  ambienteDados: string;
  contagens: Record<string, number>;
  perfisAtivos: Record<string, number>;
  alertas: { codigo: string; quantidade: number; mensagem: string }[];
  escopo: string;
};
export interface DataQualityPort {
  diagnose(signal: AbortSignal): Promise<Diagnosis>;
}
