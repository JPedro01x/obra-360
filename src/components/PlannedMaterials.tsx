import { useEffect, useState } from 'react';
import { requestApi } from '../services/http';

export type PlannedMaterial = { id: number; nome: string; quantidade: number; unidade: string };
type Store = { nome: string; endereco: string; mapa: string };

export function PlannedMaterials({ projectId, items, canManage, onSaved }: {
  projectId: number; items: PlannedMaterial[]; canManage: boolean; onSaved: () => void;
}) {
  const [area, setArea] = useState('');
  const [region, setRegion] = useState('');
  const [cepError, setCepError] = useState('');
  const [priceSearch, setPriceSearch] = useState('');
  const [searchResult, setSearchResult] = useState<{ material: string; stores: Store[] }>();
  const [mapsFallback, setMapsFallback] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [editing, setEditing] = useState<PlannedMaterial>();
  const path = `/v1/workspace/projetos/${projectId}/configuracao/materiais`;
  useEffect(() => {
    if (!/^[0-9]{5}-?[0-9]{3}$/.test(area)) return;
    const controller = new AbortController();
    requestApi<{ localidade: string }>(`/v1/workspace/projetos/${projectId}/configuracao/cep/${area}`, { signal: controller.signal })
      .then(({ localidade }) => { if (!controller.signal.aborted) setRegion(localidade); })
      .catch((cause) => { if (!controller.signal.aborted) setCepError(cause.message); });
    return () => controller.abort();
  }, [area, projectId]);

  async function search(item: PlannedMaterial) {
    const query = encodeURIComponent(`${item.nome} ${item.unidade} ${region}`);
    setPriceSearch(`https://www.google.com/search?tbm=shop&q=${query}`);
    setError('');
    setSearchResult(undefined);
    setMapsFallback('');
    setBusy(true);
    try {
      const stores = await requestApi<Store[]>(`${path}/${item.id}/lojas`, {
        method: 'POST', body: JSON.stringify({ localidade: region }),
      });
      setSearchResult({ material: item.nome, stores });
    } catch (cause) {
      setError((cause as Error).message);
      const query = encodeURIComponent(`lojas de material de construção ${item.nome} em ${region}`);
      setMapsFallback(`https://www.google.com/maps/search/?api=1&query=${query}`);
    } finally {
      setBusy(false);
    }
  }

  return <div>
    {canManage && <form key={editing?.id ?? 'new'} className="ws-setup-material-entry" onSubmit={async (event) => {
      event.preventDefault();
      const form = event.currentTarget;
      const data = new FormData(form);
      setBusy(true); setError('');
      try {
        await requestApi(editing ? `${path}/${editing.id}` : path, { method: editing ? 'PUT' : 'POST', body: JSON.stringify({
          nome: String(data.get('nome')).trim(), quantidade: Number(data.get('quantidade')), unidade: String(data.get('unidade')).trim(),
        }) });
        form.reset();
        setEditing(undefined);
        onSaved();
      } catch (cause) {
        setError((cause as Error).message);
      } finally { setBusy(false); }
    }}>
      <label>Material necessário<input name="nome" defaultValue={editing?.nome} maxLength={120} required /></label>
      <label>Quantidade<input name="quantidade" type="number" defaultValue={editing?.quantidade} min="0.001" step="0.001" required /></label>
      <label>Unidade<input name="unidade" defaultValue={editing?.unidade} maxLength={24} placeholder="Ex.: saco, m²" required /></label>
      <div className="ws-setup-actions">
        <button className="ws-secondary" disabled={busy}>{editing ? 'Salvar material' : 'Adicionar à lista'}</button>
        {editing && <button type="button" className="ws-secondary" disabled={busy} onClick={() => setEditing(undefined)}>Cancelar</button>}
      </div>
    </form>}
    {!!items.length && <>
      {canManage && <label>CEP da obra<input value={area} inputMode="numeric" autoComplete="postal-code" maxLength={9} disabled={busy} onChange={(event) => {
        setArea(event.target.value.trim()); setRegion(''); setCepError(''); setError('');
        setSearchResult(undefined); setMapsFallback(''); setPriceSearch('');
      }} /></label>}
      {cepError && <p role="alert">{cepError}</p>}
      {region && <p role="status">Região da busca: {region}</p>}
      <ul>{items.map((item) => <li key={item.id}>
        {item.nome} · {item.quantidade.toLocaleString('pt-BR')} {item.unidade}{' '}
        {canManage && <button className="ws-secondary" type="button" disabled={busy} onClick={() => setEditing(item)}>Editar material</button>}{' '}
        {canManage && <button className="ws-secondary" type="button" disabled={busy || !region} onClick={() => void search(item)}>Buscar lojas e preços</button>}
      </li>)}</ul>
    </>}
    {error && <p role="alert">{error}</p>}
    {mapsFallback && <a href={mapsFallback} target="_blank" rel="noreferrer">Abrir busca no Google Maps</a>}
    {priceSearch && <p><a href={priceSearch} target="_blank" rel="noreferrer">Consultar ofertas e preços publicados</a> · Confirme estoque, embalagem e entrega para o CEP.</p>}
    {searchResult && <section aria-label="Resultados da busca de lojas">
      <strong>Lojas para {searchResult.material}</strong>
      <p className="ws-help">Resultados do Google Maps. Confirme preço e disponibilidade com a loja.</p>
      {searchResult.stores.length ? <ul>{searchResult.stores.map((store) => <li key={store.mapa}>
        <a href={store.mapa} target="_blank" rel="noreferrer">{store.nome}</a> · {store.endereco}
      </li>)}</ul> : <p>Nenhuma loja encontrada para essa busca.</p>}
    </section>}
  </div>;
}
