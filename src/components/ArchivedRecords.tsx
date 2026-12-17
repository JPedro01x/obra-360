import { useEffect, useState } from 'react';
import { Trash2 } from 'lucide-react';
import { requestApi } from '../services/http';
import { useWorkspaceRefresh } from '../hooks/useWorkspaceRefresh';

const categories = [
  ['projetos', 'Obras e projetos'], ['equipes', 'Equipes'], ['materiais', 'Materiais'],
  ['fornecedores', 'Fornecedores'], ['documentos', 'Documentos'], ['modelos', 'Modelos 2D/3D'],
  ['candidatos', 'Candidatos'], ['lancamentos', 'Lançamentos de RH'],
];

type ArchivePage = { items: { id: number; nome: string }[]; hasNext: boolean };

export function ArchivedRecords({ hrOnly }: { hrOnly: boolean }) {
  const options = hrOnly ? categories.slice(-2) : categories;
  const [category, setCategory] = useState(options[0][0]);
  const [page, setPage] = useState(0);
  const [result, setResult] = useState<ArchivePage>();
  const [error, setError] = useState(false);
  const [actionError, setActionError] = useState('');
  const [busy, setBusy] = useState(false);
  const [refresh, setRefresh] = useState(0);
  const revision = useWorkspaceRefresh();

  useEffect(() => {
    const controller = new AbortController();
    setResult(undefined);
    setError(false);
    requestApi<ArchivePage>(`/v1/workspace/arquivados/${category}?page=${page}`, { signal: controller.signal })
      .then((data) => { if (!controller.signal.aborted) setResult(data); })
      .catch(() => { if (!controller.signal.aborted) setError(true); });
    return () => controller.abort();
  }, [category, page, revision, refresh]);

  async function change(item: ArchivePage['items'][number], permanent: boolean) {
    const name = permanent ? window.prompt(`Excluir permanentemente “${item.nome}”? Digite o nome exato para confirmar.`) : null;
    if (permanent && name !== item.nome) return;
    setActionError('');
    setBusy(true);
    const path = `/v1/workspace/arquivados/${category}/${item.id}`;
    try {
      await requestApi(permanent ? path : `${path}/restaurar`, permanent
        ? { method: 'DELETE', body: JSON.stringify({ nome: name }) }
        : { method: 'POST' });
      if (result?.items.length === 1 && page > 0) setPage(page - 1);
      setRefresh((value) => value + 1);
    } catch (cause) {
      setActionError(cause instanceof Error ? cause.message : 'Não foi possível concluir a operação.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="ws-service-panel">
      <h1><Trash2 size={22} aria-hidden="true" /> Arquivados</h1>
      <label>
        Categoria{' '}
        <select disabled={busy} value={category} onChange={(event) => { setCategory(event.target.value); setPage(0); setActionError(''); }}>
          {options.map(([id, label]) => <option value={id} key={id}>{label}</option>)}
        </select>
      </label>
      {actionError && <p className="ws-alert" role="alert">{actionError}</p>}
      {error ? <p role="alert">Não foi possível carregar os arquivados.</p>
        : !result ? <p role="status">Carregando arquivados…</p>
        : result.items.length === 0 ? <p>Nenhum registro arquivado nesta categoria.</p>
        : <table className="ws-table">
            <thead><tr><th scope="col">Registro</th><th scope="col">Ações</th></tr></thead>
            <tbody>{result.items.map((item) => (
              <tr key={item.id}>
                <td>{item.nome}</td>
                <td><div className="ws-row-actions">
                  <button className="ws-secondary" disabled={busy} onClick={() => void change(item, false)}>Desarquivar</button>
                  {!hrOnly && <button className="ws-secondary" disabled={busy} onClick={() => void change(item, true)}>Excluir permanentemente</button>}
                </div></td>
              </tr>
            ))}</tbody>
          </table>}
      <button className="ws-secondary" disabled={busy || page === 0} onClick={() => setPage(page - 1)}>Anterior</button>{' '}
      <button className="ws-secondary" disabled={busy || !result?.hasNext} onClick={() => setPage(page + 1)}>Próxima</button>
    </section>
  );
}
