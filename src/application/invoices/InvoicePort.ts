export type Option = { id: number; nome: string };
export type Invoice = {
  id: number; chaveNfe: string; numero: string; fornecedor: string; dataEmissao: string;
  valorTotal: number; status: 'PENDENTE_CONFERENCIA' | 'ENTRADA_REGISTRADA' | 'CANCELADA';
  quantidadeItens: number; criadoEm: string;
};
export type InvoiceDetail = {
  documento: Invoice;
  itens: { itemEstoqueId: number; sku: string; nome: string; unidadeMedida: string; quantidade: number; valorUnitario: number; valorTotal: number }[];
  eventos: { tipo: string; observacao: string; usuario: string; criadoEm: string }[];
};
export type Page = { items: Invoice[]; total: number; page: number; size: number };


export type InvoiceInput = {
  chaveNfe: string;
  fornecedorId: number;
  numero: string;
  dataEmissao: string;
  valorTotal: string;
  itens: { itemEstoqueId: number; quantidade: string; valorUnitario: string }[];
};

export type InvoiceOptionResource = 'fornecedores' | 'estoque';

export interface InvoicePort {
  list(page: number, query: string, signal?: AbortSignal): Promise<Page>;
  detail(id: number): Promise<InvoiceDetail>;
  create(input: InvoiceInput): Promise<Invoice>;
  registerStock(id: number): Promise<Invoice>;
  cancel(id: number, justificativa: string): Promise<Invoice>;
  options(resource: InvoiceOptionResource, search: string, signal: AbortSignal): Promise<Option[]>;
}
