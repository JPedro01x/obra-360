import type { parseBankCsv } from './bankCsv';

export type Row = Record<string, string | number | boolean | null>;
export type Option = { id: number; nome: string };
export type Page = { items: Row[]; total: number; page: number };
export type View = 'orcamentos' | 'titulos' | 'baixas' | 'extrato' | 'pedidos';
export type OrderData = {
  pedido: Row;
  fornecedor: string;
  itens: [number, number, string, string, number, number, number, number][];
  eventos: Row[];
};
export type OrderInput = {
  projetoObraId: number;
  fornecedorB2bId: number;
  justificativa: string | null;
  referenciaProposta: string | null;
  vencimento: string | null;
  itens: { itemEstoqueId: number; quantidade: number; valorUnitario: number }[];
};
export type OrderAction = 'aprovar' | 'emitir' | 'receber' | 'devolver' | 'cancelar';

export interface BusinessManagementPort {
  records(view: View, project: string, page: number, signal: AbortSignal): Promise<Page>;
  summary(project: string, signal: AbortSignal): Promise<Record<string, unknown>>;
  options(source: string, query: string, project: string | undefined, signal: AbortSignal): Promise<Option[]>;
  createOrder(input: OrderInput): Promise<void>;
  order(id: string, signal: AbortSignal): Promise<OrderData>;
  changeOrder(id: string, action: OrderAction, values: Record<string, unknown>): Promise<void>;
  importBankCsv(projetoObraId: number, conta: string, linhas: ReturnType<typeof parseBankCsv>): Promise<void>;
}
