import type { PlannedMaterial } from '../materials/PlannedMaterialsPort';

export type StepKey = 'responsaveis' | 'equipe' | 'materiais' | 'cronograma' | 'planta2d' | 'cliente';
export type Step = { etapa: StepKey; status: 'PENDENTE' | 'CONCLUIDA' | 'NAO_SE_APLICA'; quantidade: number; motivoDispensa?: string };
export type Summary = { etapas: Step[]; inicio?: string; entrega?: string;
  cronograma: (Record<string, unknown> & { id: number; nomeEtapa: string; dataInicioPrevista: string; dataFimPrevista: string })[];
  equipes: (Record<string, unknown> & { id: number; nomeEquipe: string })[];
  modelos: { id: number; nome: string }[];
  clientes?: { id: number; nome: string; unidade: string; unidadeId: number }[];
  materiais: PlannedMaterial[] };
export type ExistingTeam = { id: number; nome: string; obra: string };
export type SetupOptions = { funcionarios: { id: number; nome: string; equipeId: number; vinculado: boolean }[]; equipes: { id: number; nome: string }[] };

export interface ProjectSetupPort {
  summary(projectId: number): Promise<Summary>;
  existingTeams(projectId: number, signal: AbortSignal): Promise<ExistingTeam[]>;
  copyTeam(projectId: number, teamId: string): Promise<void>;
  options(projectId: number): Promise<SetupOptions>;
  assignEmployees(projectId: number, equipeId: number | null, funcionarios: { funcionarioId: number }[], motivo: string): Promise<void>;
  waive(projectId: number, step: StepKey, justificativa: string): Promise<void>;
  createModel(projectId: number, nome: string): Promise<{ id: number }>;
}
