import React, { useEffect, useState } from 'react';
import type { HrOption, HrOptionsPort } from '../application/hr/HrOptionsPort';
import { useWorkspaceRefresh } from '../hooks/useWorkspaceRefresh';
export function RhSelect({
  field,
  value,
  onChange,
  disabled = false,
  context,
  lookup,
  onCreateOption,
}: {
  field: { name: string; label: string; source?: string; optional?: boolean };
  value: string;
  onChange: (value: string, option?: HrOption) => void;
  disabled?: boolean;
  lookup: HrOptionsPort;
  context?: { param: string; value: string; label: string };
  onCreateOption?: (name: string, contextValue: string) => Promise<HrOption>;
}) {
  const workspaceRevision = useWorkspaceRefresh();
  const [options, setOptions] = useState<HrOption[]>([]);
  const [query, setQuery] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [newOptionName, setNewOptionName] = useState('');
  const [creating, setCreating] = useState(false);
  const waiting = !!context && !context.value;
  async function createOption() {
    const name = newOptionName.trim();
    if (!onCreateOption || !context?.value || !name || creating) return;
    setCreating(true);
    setError('');
    try {
      const created = await onCreateOption(name, context.value);
      setOptions((current) => [...current.filter((option) => option.id !== created.id), created]);
      setQuery('');
      setNewOptionName('');
      onChange(String(created.id), created);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Não foi possível cadastrar a opção.');
    } finally {
      setCreating(false);
    }
  }
  useEffect(() => {
    const c = new AbortController();
    setOptions([]);
    setError('');
    if (waiting) {
      setLoading(false);
      return () => c.abort();
    }
    setLoading(true);
    const timer = setTimeout(
      () =>
        lookup.list(field.source, query, context, c.signal)
          .then((value) => {
            if (!c.signal.aborted) {
              setOptions(value);
              setError('');
            }
          })
          .catch((e) => {
            if (!c.signal.aborted) setError(e.message);
          })
          .finally(() => {
            if (!c.signal.aborted) setLoading(false);
          }),
      query ? 250 : 0,
    );
    return () => {
      clearTimeout(timer);
      c.abort();
    };
  }, [lookup, field.source, query, context?.param, context?.value, waiting, workspaceRevision]);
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
        onChange={(e) => onChange(e.target.value, options.find((option) => String(option.id) === e.target.value))}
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
        <small>
          {onCreateOption
            ? `Nenhum cargo ativo para este ${context?.label || 'departamento'}. Cadastre abaixo.`
            : 'Nenhum cadastro encontrado para esta seleção.'}
        </small>
      )}
      {error && <small role="alert">{error}</small>}
      {onCreateOption && (
        <div className="rh-select-create">
          <input
            aria-label={`Nova opção: ${field.label}`}
            placeholder="Cadastrar nova função/cargo"
            maxLength={150}
            value={newOptionName}
            disabled={disabled || waiting || creating}
            onChange={(event) => setNewOptionName(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === 'Enter') {
                event.preventDefault();
                void createOption();
              }
            }}
          />
          <button
            className="ws-secondary"
            type="button"
            disabled={disabled || waiting || creating || !newOptionName.trim()}
            onClick={() => void createOption()}
          >
            {creating ? 'Cadastrando…' : 'Adicionar cargo'}
          </button>
        </div>
      )}
    </div>
  );
}
