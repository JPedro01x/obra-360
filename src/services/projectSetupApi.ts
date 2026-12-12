import type { ProjectSetupPort } from '../application/projects/ProjectSetupPort';
import { requestApi } from './http';

const projectPath = (id: number) => `/v1/workspace/projetos/${id}`;
const configuration = (id: number) => `${projectPath(id)}/configuracao`;

export const projectSetupApi: ProjectSetupPort = {
  summary: (id) => requestApi(configuration(id)),
  existingTeams: (id, signal) => requestApi(`${configuration(id)}/equipes-disponiveis`, { signal }),
  copyTeam: (id, teamId) => requestApi(`${configuration(id)}/equipes/${teamId}`, { method: 'POST' }),
  options: (id) => requestApi(`${configuration(id)}/opcoes`),
  assignEmployees: (id, equipeId, funcionarios, motivo) => requestApi(`${projectPath(id)}/responsaveis`, {
    method: 'PUT', body: JSON.stringify({ equipeId, funcionarios, motivo }),
  }),
  waive: (id, step, justificativa) => requestApi(`${configuration(id)}/${step}/dispensa`, {
    method: 'PUT', body: JSON.stringify({ justificativa }),
  }),
  createModel: (projetoObraId, nome) => requestApi('/v1/workspace/modelador/modelos', {
    method: 'POST', body: JSON.stringify({ projetoObraId, nome }),
  }),
};
