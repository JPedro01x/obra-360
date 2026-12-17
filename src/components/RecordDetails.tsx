import React, { useEffect, useRef, useState } from 'react';
import { requestApi } from '../services/http';
import { useWorkspaceRefresh } from '../hooks/useWorkspaceRefresh';
import './recordDetails.css';

type Value = string | number | boolean | null;
type Section = {
  key: string;
  title: string;
  resource: string;
  columns: { label: string; type: string }[];
  rows: Value[][];
  total: number;
  page: number;
};
type Detail = {
  registro: Record<string, Value>;
  indicadores: { label: string; value: Value; type: string; note: string }[];
  secoes: Section[];
};
type Definition = Pick<import('./workspace/types').Resource, 'title' | 'columns'>;
export type DetailTarget = { resource: string; id: string };
type EditOption = { id: string | number; nome: string };
type EditField = { key: string; label: string; type?: 'text' | 'date' | 'number' | 'select'; step?: string; options?: EditOption[] };
type Editor = { method: 'PUT' | 'PATCH'; roles: string[]; fields: EditField[] };
const editors: Record<string, Editor> = {
  projetos: { method: 'PUT', roles: ['SUPER_ADMIN', 'GERENTE_OBRA', 'INCORPORADOR'], fields: [
    { key: 'nome', label: 'Nome do projeto' }, { key: 'engenheiroResponsavelId', label: 'Engenheiro responsável', type: 'select' },
    { key: 'vgvEstimado', label: 'VGV estimado (R$)', type: 'number', step: '0.01' }, { key: 'areaTotalM2', label: 'Área total (m²)', type: 'number', step: '0.01' },
    { key: 'dataInicio', label: 'Data de início', type: 'date' }, { key: 'dataPrevisaoFim', label: 'Entrega prevista', type: 'date' },
  ] },
  equipes: { method: 'PATCH', roles: ['SUPER_ADMIN', 'GERENTE_OBRA', 'ENGENHEIRO', 'MESTRE_OBRA'], fields: [
    { key: 'nomeEquipe', label: 'Nome da equipe' }, { key: 'especialidade', label: 'Especialidade' }, { key: 'quantidadeOperarios', label: 'Quantidade de operários', type: 'number', step: '1' },
  ] },
  estoque: { method: 'PATCH', roles: ['SUPER_ADMIN', 'GERENTE_OBRA', 'ENGENHEIRO', 'ALMOXARIFE'], fields: [
    { key: 'nome', label: 'Nome do material' }, { key: 'categoria', label: 'Categoria' }, { key: 'estoqueMinimo', label: 'Estoque mínimo', type: 'number', step: '0.0001' }, { key: 'custoUnitarioMedio', label: 'Custo unitário médio (R$)', type: 'number', step: '0.01' },
  ] },
  fornecedores: { method: 'PATCH', roles: ['SUPER_ADMIN', 'GERENTE_OBRA', 'FINANCEIRO', 'INCORPORADOR'], fields: [
    { key: 'razaoSocial', label: 'Razão social' }, { key: 'categoriaFornecimento', label: 'Categoria', type: 'select', options: [
      { id: 'INSUMOS', nome: 'Insumos' }, { id: 'FROTAS', nome: 'Frotas' }, { id: 'SERVICOS', nome: 'Serviços' },
    ] },
  ] },
  cronograma: { method: 'PATCH', roles: ['SUPER_ADMIN', 'GERENTE_OBRA', 'ENGENHEIRO'], fields: [
    { key: 'nomeEtapa', label: 'Nome da etapa' }, { key: 'ordemExecucao', label: 'Ordem de execução', type: 'number', step: '1' }, { key: 'dataInicioPrevista', label: 'Início previsto', type: 'date' }, { key: 'dataFimPrevista', label: 'Fim previsto', type: 'date' },
  ] },
};
function display(value: Value | undefined, type = 'text'): string {
  if (value === null || value === undefined || value === '') return 'Não informado';
  if (typeof value === 'boolean') return value ? 'Sim' : 'Não';
  if (type === 'money')
    return Number(value).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
  if (type === 'percent')
    return `${Number(value).toLocaleString('pt-BR', { maximumFractionDigits: 2 })}%`;
  if (type === 'date') {
    const parsed = new Date(String(value).length === 10 ? `${value}T12:00:00` : String(value));
    return Number.isNaN(parsed.getTime()) ? String(value) : parsed.toLocaleDateString('pt-BR');
  }
  return String(value);
}
export function RecordDetails({
  target,
  definition,
  onClose,
  onModel,
  onDocument,
  canDownload,
  role,
}: {
  target: DetailTarget;
  definition: (resource: string) => Definition | undefined;
  onClose: () => void;
  onModel: (project: string, model: number) => void;
  onDocument: (id: string, filename: string) => Promise<void>;
  canDownload: boolean;
  role: string;
}) {
  const workspaceRevision = useWorkspaceRefresh();
  const dialog = useRef<HTMLDialogElement>(null);
  const [history, setHistory] = useState<DetailTarget[]>([target]);
  const current = history[history.length - 1];
  const [data, setData] = useState<Detail | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [reload, setReload] = useState(0);
  const [editing, setEditing] = useState(false);
  const [editValues, setEditValues] = useState<Record<string, string>>({});
  const [editOptions, setEditOptions] = useState<EditOption[]>([]);
  const [savedNotice, setSavedNotice] = useState('');
  const generation = useRef(0);
  const title = definition(current.resource)?.title || 'Cadastro';
  const editor = editors[current.resource];
  const canEdit = Boolean(editor?.roles.includes(role));
  const heading = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    dialog.current?.showModal();
    return () => dialog.current?.close();
  }, []);
  useEffect(() => {
    const controller = new AbortController();
    const token = ++generation.current;
    setData(null);
    setError('');
    setLoading(true);
    requestApi<Detail>(`/v1/workspace/detalhes/${current.resource}/${current.id}`, {
      signal: controller.signal,
    })
      .then((value) => {
        if (generation.current === token) setData(value);
      })
      .catch((e) => {
        if (!controller.signal.aborted) setError(e.message);
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    heading.current?.focus();
    return () => controller.abort();
  }, [current.resource, current.id, reload, workspaceRevision]);
  async function changePage(section: Section, page: number) {
    const token = generation.current;
    setBusy(true);
    setError('');
    try {
      const result = await requestApi<Detail>(
        `/v1/workspace/detalhes/${current.resource}/${current.id}?secao=${encodeURIComponent(section.key)}&page=${page}`,
      );
      if (generation.current === token)
        setData(
          (previous) =>
            previous && {
              ...previous,
              secoes: previous.secoes.map((s) =>
                s.key === section.key ? result.secoes.find((n) => n.key === s.key) || s : s,
              ),
            },
        );
    } catch (e) {
      if (generation.current === token) setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }
  async function download(id: string, filename: string) {
    setBusy(true);
    setError('');
    try {
      await onDocument(id, filename);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }
  async function startEditing() {
    if (!data || !editor || !canEdit) return;
    setError('');
    setSavedNotice('');
    const values: Record<string, string> = {};
    for (const field of editor.fields) {
      const value = data.registro[field.key];
      values[field.key] = value === null || value === undefined ? '' : String(value).slice(0, field.type === 'date' ? 10 : undefined);
    }
    if (current.resource === 'projetos') {
      try {
        const engineers = await requestApi<{ id: number; nome: string }[]>('/v1/workspace/engenheiros');
        setEditOptions(engineers);
        if (!engineers.some((option) => String(option.id) === values.engenheiroResponsavelId))
          values.engenheiroResponsavelId = '';
      } catch (e) {
        setError((e as Error).message);
        return;
      }
    }
    setEditValues(values);
    setEditing(true);
  }
  async function saveEdits(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!editor || !data || !canEdit) return;
    setBusy(true);
    setError('');
    try {
      const payload: Record<string, string | number> = {};
      for (const field of editor.fields) {
        const value = editValues[field.key] ?? '';
        payload[field.key] = field.type === 'number' || field.key === 'engenheiroResponsavelId' ? Number(value) : value.trim();
      }
      await requestApi(`/v1/workspace/${current.resource}/${current.id}`, { method: editor.method, body: JSON.stringify(payload) });
      setEditing(false);
      setSavedNotice('Alterações salvas.');
      setReload((n) => n + 1);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <dialog
      ref={dialog}
      className="ws ws-form-dialog ws-detail-dialog"
      aria-label={`Detalhes: ${title}`}
      onCancel={(e) => {
        e.preventDefault();
        if (!busy) onClose();
      }}
    >
      <section className="ws-modal ws-detail-panel">
        <header>
          <div>
            <p className="ws-eyebrow">VISÃO DO CADASTRO</p>
            <h2 ref={heading} tabIndex={-1}>
              {title} · #{current.id}
            </h2>
          </div>
          <button
            className="ws-secondary"
            aria-label="Fechar detalhes"
            disabled={busy}
            onClick={onClose}
          >
            Fechar
          </button>
        </header>
        <div className="ws-detail-tools">
          {canEdit && !editing && (
            <button className="ws-secondary" disabled={busy || loading || !data} onClick={() => void startEditing()}>
              Editar dados
            </button>
          )}
          {savedNotice && <span role="status">{savedNotice}</span>}
          {history.length > 1 && (
            <button
              className="ws-secondary"
              disabled={busy || loading}
              onClick={() => setHistory((h) => h.slice(0, -1))}
            >
              Voltar ao cadastro anterior
            </button>
          )}
          <button
            className="ws-secondary"
            disabled={busy || loading}
            onClick={() => setReload((n) => n + 1)}
          >
            Atualizar detalhes
          </button>
        </div>
        {loading && <p role="status">Consultando cadastro e vínculos…</p>}
        {error && (
          <p role="alert" className="ws-alert">
            {error}
          </p>
        )}
        {data && (
          <>
            {editing && editor && (
              <form className="ws-detail-edit" onSubmit={(event) => void saveEdits(event)}>
                <h3>Editar dados permitidos</h3>
                <div className="ws-detail-edit-grid">
                  {editor.fields.map((field) => (
                    <label key={field.key}>
                      <span>{field.label}</span>
                      {field.type === 'select' ? (
                        <select aria-label={field.label} required value={editValues[field.key] || ''} onChange={(event) => setEditValues((currentValues) => ({ ...currentValues, [field.key]: event.target.value }))}>
                          <option value="">Selecione…</option>
                          {(field.options || editOptions).map((option) => <option key={option.id} value={option.id}>{option.nome}</option>)}
                        </select>
                      ) : (
                        <input aria-label={field.label} type={field.type || 'text'} required min={field.type === 'number' ? 0 : undefined} step={field.step} value={editValues[field.key] || ''} onChange={(event) => setEditValues((currentValues) => ({ ...currentValues, [field.key]: event.target.value }))} />
                      )}
                    </label>
                  ))}
                </div>
                <div className="ws-detail-tools">
                  <button className="ws-primary" type="submit" disabled={busy}>Salvar alterações</button>
                  <button className="ws-secondary" type="button" disabled={busy} onClick={() => setEditing(false)}>Cancelar</button>
                </div>
              </form>
            )}
            <dl className="ws-detail-fields">
              {[['id', 'Código'], ...(definition(current.resource)?.columns || [])].map(
                ([key, label, type]) => (
                  <div key={key}>
                    <dt>{label}</dt>
                    <dd>{display(data.registro[key], type)}</dd>
                  </div>
                ),
              )}
            </dl>
            {data.indicadores.length > 0 && (
              <section className="ws-detail-metrics" aria-label="Indicadores da obra">
                {data.indicadores.map((metric) => (
                  <article key={metric.label}>
                    <h3>{metric.label}</h3>
                    <strong>{display(metric.value, metric.type)}</strong>
                    <p>{metric.note}</p>
                    {metric.type === 'percent' && metric.value !== null && (
                      <progress aria-label={metric.label} value={Number(metric.value)} max={100} />
                    )}
                  </article>
                ))}
              </section>
            )}
            <p className="ws-help">
              Dados e vínculos cadastrados no banco, conforme seu perfil. Ausência de vínculo não
              significa ausência de atividade. Os valores exibidos não substituem a apuração
              financeira completa.
            </p>
            {data.secoes.map((section) => (
              <section className="ws-detail-section" key={section.key} aria-label={section.title}>
                <h3>
                  {section.title} <span>({section.total.toLocaleString('pt-BR')})</span>
                </h3>
                {section.rows.length === 0 ? (
                  <p className="ws-help">Nenhum vínculo cadastrado.</p>
                ) : (
                  <div
                    className="ws-detail-table"
                    tabIndex={0}
                    role="region"
                    aria-label={`Tabela: ${section.title}`}
                  >
                    <table>
                      <caption className="sr-only">{section.title}</caption>
                      <thead>
                        <tr>
                          {section.columns.map((c, i) => (
                            <th key={i} scope="col">
                              {c.label}
                            </th>
                          ))}
                          {(section.resource ||
                            ['plantas', 'documentos'].includes(section.key)) && (
                            <th scope="col">Ações</th>
                          )}
                        </tr>
                      </thead>
                      <tbody>
                        {section.rows.map((row) => (
                          <tr key={String(row[0])}>
                            {row.map((value, i) => (
                              <td key={i}>{display(value, section.columns[i]?.type)}</td>
                            ))}
                            {(section.resource ||
                              ['plantas', 'documentos'].includes(section.key)) && (
                              <td>
                                <div className="ws-row-actions">
                                  {section.resource && (
                                    <button
                                      className="ws-secondary"
                                      disabled={busy}
                                      onClick={() =>
                                        setHistory((h) => [
                                          ...h,
                                          { resource: section.resource, id: String(row[0]) },
                                        ])
                                      }
                                    >
                                      Ver detalhes
                                    </button>
                                  )}
                                  {section.key === 'plantas' && (
                                    <button
                                      className="ws-secondary"
                                      disabled={busy}
                                      onClick={() => onModel(current.id, Number(row[0]))}
                                    >
                                      Abrir planta
                                    </button>
                                  )}
                                  {section.key === 'documentos' && canDownload && (
                                    <button
                                      className="ws-secondary"
                                      disabled={busy}
                                      onClick={() =>
                                        void download(String(row[0]), String(row[3] || 'documento'))
                                      }
                                    >
                                      Baixar arquivo
                                    </button>
                                  )}
                                </div>
                              </td>
                            )}
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
                {section.total > 10 && (
                  <nav className="ws-detail-pages" aria-label={`Paginação: ${section.title}`}>
                    <button
                      className="ws-secondary"
                      disabled={busy || section.page === 0}
                      onClick={() => void changePage(section, section.page - 1)}
                    >
                      Anterior
                    </button>
                    <span>
                      Página {section.page + 1} de {Math.ceil(section.total / 10)}
                    </span>
                    <button
                      className="ws-secondary"
                      disabled={busy || (section.page + 1) * 10 >= section.total}
                      onClick={() => void changePage(section, section.page + 1)}
                    >
                      Próxima
                    </button>
                  </nav>
                )}
              </section>
            ))}
          </>
        )}
      </section>
    </dialog>
  );
}
