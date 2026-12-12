import type { PlannedMaterialsPort } from '../application/materials/PlannedMaterialsPort';
import { requestApi } from './http';

const configurationPath = (projectId: number) => `/v1/workspace/projetos/${projectId}/configuracao`;

export const plannedMaterialsApi: PlannedMaterialsPort = {
  region: (projectId, cep, signal) => requestApi(`${configurationPath(projectId)}/cep/${cep}`, { signal }),
  stores: (projectId, materialId, cep) => requestApi(
    `${configurationPath(projectId)}/materiais/${materialId}/lojas`,
    { method: 'POST', body: JSON.stringify({ cep }) },
  ),
  save: (projectId, material, materialId) => {
    const base = `${configurationPath(projectId)}/materiais`;
    return requestApi(materialId === undefined ? base : `${base}/${materialId}`, {
      method: materialId === undefined ? 'POST' : 'PUT',
      body: JSON.stringify(material),
    });
  },
};
