export type HrOption = { id: number; nome: string };
export type HrOptionContext = { param: string; value: string };

export interface HrOptionsPort {
  list(source: string | undefined, query: string, context: HrOptionContext | undefined, signal: AbortSignal): Promise<HrOption[]>;
}
