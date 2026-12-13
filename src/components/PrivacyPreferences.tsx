import { useEffect, useState } from 'react';
import type { PrivacyPort, PrivacyPreference, PublicPrivacyInfo } from '../application/privacy/PrivacyPort';
import { ObraLoading } from './ObraLoading';

export function LegalLinks({ privacy }: { privacy: PrivacyPort }) {
  const [info, setInfo] = useState<PublicPrivacyInfo>();
  useEffect(() => {
    const controller = new AbortController();
    privacy.publicInfo(controller.signal)
      .then((value) => { if (!controller.signal.aborted) setInfo(value); }).catch(() => {});
    return () => controller.abort();
  }, [privacy]);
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

export function CookiePreferences({ onChange, privacy }: {
  onChange: (choice: string) => void;
  privacy: PrivacyPort;
}) {
  const [expanded, setExpanded] = useState(false);
  return <div className="legal-cookies">
    {expanded ? (
      <section aria-label="Preferências de cookies">
        <p>Usamos armazenamento necessário para sessão e preferências. Você pode permitir ou recusar o login opcional com Google, que carrega recursos de terceiros.</p>
        <button type="button" onClick={() => { onChange('refused'); setExpanded(false); }}>Recusar opcionais</button>
        <button type="button" onClick={() => { onChange('google'); setExpanded(false); }}>Permitir login com Google</button>
        <LegalLinks privacy={privacy} />
      </section>
    ) : <button type="button" onClick={() => setExpanded(true)}>Preferências de cookies</button>}
  </div>;
}

export function PrivacyPreferences({ onAccepted, onExit, privacy }: {
  onAccepted?: () => void;
  onExit?: () => void;
  privacy: PrivacyPort;
}) {
  const [saved, setSaved] = useState<PrivacyPreference>();
  const [agree, setAgree] = useState(false);
  const [marketing, setMarketing] = useState(false);
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    privacy.read(controller.signal).then((value) => {
      if (controller.signal.aborted) return;
      setSaved(value);
      setMarketing(value.marketing);
      if (value.aceitou) onAccepted?.();
    }).catch(() => {
      if (!controller.signal.aborted) setMessage('Não foi possível carregar as preferências.');
    });
    return () => controller.abort();
  }, [onAccepted, privacy, retry]);

  if (onAccepted && !saved && !message)
    return <ObraLoading message="Carregando políticas e preferências de privacidade…" fullPage />;

  return <section className="ws-service-panel legal-preferences">
    <h1>{onAccepted ? 'Termos de Uso e Privacidade' : 'Preferências de privacidade'}</h1>
    <LegalLinks privacy={privacy} />
    <p>Em Conta e atendimento, solicite acesso, correção, exportação ou exclusão de dados.</p>
    {saved ? <form onSubmit={async (event) => {
      event.preventDefault();
      if (busy || (!saved.aceitou && !agree)) return;
      setBusy(true);
      setMessage('');
      try {
        const value = await privacy.save({ versao: saved.versao, aceitou: agree, marketing });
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
