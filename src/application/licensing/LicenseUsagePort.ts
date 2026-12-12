export type LicenseUsageSnapshot = {
  plano: string;
  usuariosAtivos: number;
  convitesPendentes: number;
  projetos: number;
  modelos: number;
  limiteUsuarios: number;
  limiteProjetos: number;
  limiteModelos: number;
};
export interface LicenseUsagePort {
  usage(signal: AbortSignal): Promise<LicenseUsageSnapshot>;
}
