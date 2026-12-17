import React, { useEffect, useState } from 'react';
import { ApiError, requestApi } from '../services/http';
import { useWorkspaceRefresh } from '../hooks/useWorkspaceRefresh';
type Option = { id: number; nome: string };
const api = <T,>(path: string, options?: RequestInit) =>
  requestApi<T>(`/v1/workspace/rh${path}`, options);
export function RhSelect({
  field,
  value,
  onChange,
  disabled = false,
  context,
}: {
  field: { name: string; label: string; source?: string; optional?: boolean };
  value: string;
  onChange: (value: string) => void;
  disabled?: boolean;
  context?: { param: string; value: string; label: string };
}) {
  const workspaceRevision = useWorkspaceRefresh();
  const [options, setOptions] = useState<Option[]>([]);
  const [query, setQuery] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const waiting = !!context && !context.value;
  useEffect(() => {
    const c = new AbortController();
    setOptions([]);
    setError('');
    if (waiting) {
      setLoading(false);
      return () => c.abort();
    }
    setLoading(true);
    const timer = setTimeout(async () => {
      try {
        let value: Option[];
        if (field.source === 'cargos' && context?.value) {
          const filter = `q=${encodeURIComponent(query)}&departamentoId=${encodeURIComponent(context.value)}`;
          try {
            value = await api<Option[]>(`/opcoes/cargos?${filter}`, { signal: c.signal });
          } catch (cause) {
            if (!(cause instanceof ApiError) || cause.status !== 404) throw cause;
            const structure = await api<{ items: Array<{
              id: number;
              nome: string;
              tipo: string;
              departamentoId: number | null;
              ativo: boolean;
            }> }>(`/registros/estrutura?page=0&size=100&q=${encodeURIComponent(query)}`, {
              signal: c.signal,
            });
            value = structure.items
              .filter((item) => item.tipo === 'CARGO' && item.ativo && String(item.departamentoId) === context.value)
              .map(({ id, nome }) => ({ id, nome }));
          }
        } else {
          value = await api<Option[]>(
            `/opcoes/${field.source}?q=${encodeURIComponent(query)}${context?.value ? `&${context.param}=${encodeURIComponent(context.value)}` : ''}`,
            { signal: c.signal },
          );
        }
        if (!c.signal.aborted) {
          setOptions(value);
          setError('');
        }
      } catch (cause) {
        if (!c.signal.aborted) setError((cause as Error).message);
      } finally {
        if (!c.signal.aborted) setLoading(false);
      }
    }, query ? 250 : 0);
    return () => {
      clearTimeout(timer);
      c.abort();
    };
  }, [field.source, query, context?.param, context?.value, waiting, workspaceRevision]);
  return (
    <div className="rh-select">
      <input
        aria-label={`Buscar opções: ${field.label}`}
        placeholder="Buscar opções pelo nome…"
        value={query}
        disabled={disabled || waiting}
        onChange={(e) => setQuery(e.target.value)}
      />
      <select
        aria-label={field.label}
        name={field.name}
        required={!field.optional}
        value={value}
        disabled={disabled || waiting || loading || !!error}
        onChange={(e) => onChange(e.target.value)}
      >
        <option value="">{field.optional ? 'Sem vínculo' : 'Selecione…'}</option>
        {value && !options.some((o) => String(o.id) === value) && (
          <option value={value}>Registro #{value}</option>
        )}
        {options.map((o) => (
          <option value={o.id} key={o.id}>
            {o.nome} · #{o.id}
          </option>
        ))}
      </select>
      {waiting && <small>Selecione primeiro o {context?.label}.</small>}
      {!waiting && !loading && !error && !options.length && (
        <small>Nenhum cadastro encontrado para esta seleção.</small>
      )}
      {error && <small role="alert">{error}</small>}
    </div>
  );
}
