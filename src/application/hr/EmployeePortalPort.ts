export type Profile = {
  nome: string;
  matricula: string;
  situacao: string;
  admissao: string;
  departamento: string;
  cargo: string;
  jornadaSemanalMinutos: number;
};
export type Attendance = {
  id: number;
  data: string;
  entrada: string;
  saida: string;
  minutosTrabalhados: number;
  situacao: string;
};
export type Payroll = { id: number; competencia: string; situacao: string };
export type Statement = {
  competencia: string;
  situacao: string;
  proventos: number;
  descontos: number;
  liquido: number;
  lancamentos: { codigo: string; descricao: string; natureza: string; valor: number }[];
};

export interface EmployeePortalPort {
  profile(signal: AbortSignal): Promise<Profile>;
  payrolls(signal: AbortSignal): Promise<Payroll[]>;
  attendance(page: number, signal: AbortSignal): Promise<{ items: Attendance[]; total: number }>;
  statement(payrollId: string, signal: AbortSignal): Promise<Statement>;
}
