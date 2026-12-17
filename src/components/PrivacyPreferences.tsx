import { useEffect, useState } from 'react';
import { requestApi } from '../services/http';

type Preference = { versao: string; aceitou: boolean; marketing: boolean };
const endpoint = '/v1/privacidade/preferencias';

export function LegalLinks() {
  const [info, setInfo] = useState<{ email: string; empresa: string; cnpj: string; endereco: string }>();
  useEffect(() => {
    const controller = new AbortController();
    requestApi<NonNullable<typeof info>>('/v1/privacidade/publico', { signal: controller.signal })
      .then((value) => { if (!controller.signal.aborted) setInfo(value); }).catch(() => {});
    return () => controller.abort();
  }, []);
  return <div>
    <p>
    <a href="/privacidade.html" target="_blank" rel="noreferrer">Política de Privacidade</a>
    {' · '}
    <a href="/termos.html" target="_blank" rel="noreferrer">Termos de Uso</a>
    </p>
    {info?.empresa && <p>{info.empresa}</p>}
    {info?.cnpj && <p>CNPJ {info.cnpj}</p>}
    {info?.endereco && <p>{info.endereco}</p>}
    {info?.email && <p>Privacidade <a href={`mailto:${info.email}`}>{info.email}</a></p>}
  </div>;
}

export function CookiePreferences({ onChange }: {
  onChange: (choice: string) => void;
}) {
  const [expanded, setExpanded] = useState(false);
  return <div className="legal-cookies">
    {expanded ? (
      <section aria-label="Preferências de cookies">
        <p>Usamos armazenamento necessário para sessão e preferências. Você pode permitir ou recusar o login opcional com Google, que carrega recursos de terceiros.</p>
        <button type="button" onClick={() => { onChange('refused'); setExpanded(false); }}>Recusar opcionais</button>
        <button type="button" onClick={() => { onChange('google'); setExpanded(false); }}>Permitir login com Google</button>
        <LegalLinks />
      </section>
    ) : <button type="button" onClick={() => setExpanded(true)}>Preferências de cookies</button>}
  </div>;
}

export function PrivacyPreferences({ onAccepted, onExit }: {
  onAccepted?: () => void;
  onExit?: () => void;
}) {
  const [saved, setSaved] = useState<Preference>();
  const [agree, setAgree] = useState(false);
  const [marketing, setMarketing] = useState(false);
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    requestApi<Preference>(endpoint, { signal: controller.signal }).then((value) => {
      if (controller.signal.aborted) return;
      setSaved(value);
      setMarketing(value.marketing);
      if (value.aceitou) onAccepted?.();
    }).catch(() => {
      if (!controller.signal.aborted) setMessage('Não foi possível carregar as preferências.');
    });
    return () => controller.abort();
  }, [onAccepted, retry]);

  return <section className="ws-service-panel legal-preferences">
    <h1>{onAccepted ? 'Termos de Uso e Privacidade' : 'Preferências de privacidade'}</h1>
    <LegalLinks />
    <p>Em Conta e atendimento, solicite acesso, correção, exportação ou exclusão de dados.</p>
    {saved ? <form onSubmit={async (event) => {
      event.preventDefault();
      if (busy || (!saved.aceitou && !agree)) return;
      setBusy(true);
      setMessage('');
      try {
        const value = await requestApi<Preference>(endpoint, {
          method: 'POST',
          body: JSON.stringify({ versao: saved.versao, aceitou: agree, marketing }),
        });
        setSaved(value);
        setMessage('Preferências salvas.');
        if (value.aceitou) onAccepted?.();
      } catch {
        setMessage('Não foi possível salvar. Tente novamente.');
      } finally {
        setBusy(false);
      }
    }}>
      {!saved.aceitou && <label><input type="checkbox" required checked={agree} onChange={(event) => setAgree(event.target.checked)} /> Aceito os Termos de Uso da versão {saved.versao}.</label>}
      <label><input type="checkbox" checked={marketing} onChange={(event) => setMarketing(event.target.checked)} /> Quero receber comunicações de marketing por e-mail (opcional).</label>
      <button className="ws-primary" disabled={busy || (!saved.aceitou && !agree)}>{onAccepted ? 'Continuar' : 'Salvar preferências'}</button>
    </form> : message ? <button className="ws-secondary" onClick={() => { setMessage(''); setRetry((value) => value + 1); }}>Tentar novamente</button> : <p role="status">Carregando preferências…</p>}
    {message && <p role="status">{message}</p>}
    {onExit && <button className="ws-secondary" onClick={onExit}>Sair</button>}
  </section>;
}
