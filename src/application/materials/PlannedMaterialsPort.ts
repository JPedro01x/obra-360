export type PlannedMaterial = { id: number; nome: string; quantidade: number; unidade: string };
export type MaterialInput = Omit<PlannedMaterial, 'id'>;
export type MaterialStore = { nome: string; endereco: string; mapa: string; distanciaKm: number };

export interface PlannedMaterialsPort {
  region(projectId: number, cep: string, signal: AbortSignal): Promise<{ localidade: string }>;
  stores(projectId: number, materialId: number, cep: string): Promise<MaterialStore[]>;
  save(projectId: number, material: MaterialInput, materialId?: number): Promise<void>;
}
