import type { InvoiceInput } from './InvoicePort';

export type DraftLine = {
  draftId: string;
  itemEstoqueId: string;
  quantidade: string;
  valorUnitario: string;
};

export function estimateInvoiceTotal(lines: DraftLine[]): number {
  return lines.reduce((sum, line) => {
    const quantity = Number(line.quantidade);
    const unit = Number(line.valorUnitario);
    return sum + (Number.isFinite(quantity) && Number.isFinite(unit) ? Math.round(quantity * unit * 100) / 100 : 0);
  }, 0);
}

export function prepareInvoice(
  draft: Omit<InvoiceInput, 'itens'>,
  lines: DraftLine[],
): InvoiceInput {
  const chaveNfe = draft.chaveNfe.replace(/\D/g, '');
  if (chaveNfe.length !== 44) throw new Error('A chave da NF-e deve conter 44 dígitos.');
  if (lines.some((line) => !line.itemEstoqueId || !Number.isFinite(Number(line.quantidade))
    || Number(line.quantidade) <= 0 || !Number.isFinite(Number(line.valorUnitario)) || Number(line.valorUnitario) < 0)) {
    throw new Error('Complete cada linha com material, quantidade positiva e preço unitário válido.');
  }
  const ids = lines.map((line) => Number(line.itemEstoqueId));
  if (new Set(ids).size !== ids.length) {
    throw new Error('O mesmo material não pode aparecer em duas linhas. Some as quantidades em uma linha.');
  }
  return {
    ...draft,
    chaveNfe,
    numero: draft.numero.trim(),
    itens: lines.map(({ itemEstoqueId, quantidade, valorUnitario }) => ({
      itemEstoqueId: Number(itemEstoqueId),
      quantidade,
      valorUnitario,
    })),
  };
}
