import React, { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, Circle, ExternalLink, RefreshCw, X } from 'lucide-react';
import type { ExistingTeam, ProjectSetupPort, SetupOptions, Step, StepKey, Summary } from '../application/projects/ProjectSetupPort';
import { useWorkspaceRefresh } from '../hooks/useWorkspaceRefresh';
import { PlannedMaterials } from './PlannedMaterials';
import type { PlannedMaterialsPort } from '../application/materials/PlannedMaterialsPort';

import { createOperations, rowOperations, type OperationDefinition } from './OperationForms';

const dateLabel = (value?: string) => value ? value.split('-').reverse().join('/') : 'Não informada';
const labels: Record<StepKey, string> = {
  responsaveis: 'Responsáveis e funcionários', equipe: 'Equipe da obra', materiais: 'Materiais',
  cronograma: 'Prazo e cronograma', planta2d: 'Planta 2D', cliente: 'Cliente e acesso à unidade',
};
const destinations: Partial<Record<StepKey, string>> = {
  equipe: 'equipes', materiais: 'estoque', cronograma: 'cronograma', cliente: 'unidades',
};
const waivableSteps: StepKey[] = ['materiais', 'planta2d', 'cliente'];

export function ProjectSetupWizard({ projectId, role, onClose, onNavigate, onOpenModeler, plan, onPlanChange, onClientAccess, onOperation, onChanged, setup, materials }: {
  projectId: number; role: string; onClose: () => void; onNavigate: (page: string) => void;
  onOpenModeler: (projectId: number, modelId: number, file?: File) => void; onChanged: () => void;
  setup: ProjectSetupPort;
  materials: PlannedMaterialsPort;
  plan?: File;
  onPlanChange: (file?: File) => Promise<void>;
  onClientAccess: (entry?: { id: number; unidade: string }) => void;
  onOperation: (operation: OperationDefinition) => void;
}) {
  const workspaceRevision = useWorkspaceRefresh();
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [options, setOptions] = useState<SetupOptions | null>(null);
  const [selectedEmployees, setSelectedEmployees] = useState<number[]>([]);
  const [selectedTeam, setSelectedTeam] = useState('');
  const [reason, setReason] = useState('');
  const [savingAssignment, setSavingAssignment] = useState(false);
  const [openWaivers, setOpenWaivers] = useState<Partial<Record<StepKey, boolean>>>({});
  const [waiverReasons, setWaiverReasons] = useState<Partial<Record<StepKey, string>>>({});
  const [savingWaiver, setSavingWaiver] = useState(false);
  const canManage = ['SUPER_ADMIN', 'GERENTE_OBRA', 'ENGENHEIRO', 'INCORPORADOR'].includes(role);
  const [openingModel, setOpeningModel] = useState(false);
  const canManageTeam = ['SUPER_ADMIN', 'GERENTE_OBRA', 'ENGENHEIRO', 'MESTRE_OBRA'].includes(role);
  const canManageMaterials = ['SUPER_ADMIN', 'GERENTE_OBRA', 'ENGENHEIRO', 'ALMOXARIFE'].includes(role);
  const canManageSchedule = ['SUPER_ADMIN', 'GERENTE_OBRA', 'ENGENHEIRO'].includes(role);
  const canEditModel = ['SUPER_ADMIN', 'GERENTE_OBRA', 'ENGENHEIRO', 'ARQUITETO'].includes(role);
  const [existingTeams, setExistingTeams] = useState<ExistingTeam[]>([]);
  const [sourceTeam, setSourceTeam] = useState('');
  const [copyingTeam, setCopyingTeam] = useState(false);
  const load = useCallback(async () => {
    setLoading(true); setError('');
    try { setSummary(await setup.summary(projectId)); }
    catch (e) { setError((e as Error).message); }
    finally { setLoading(false); }
  }, [projectId, setup, workspaceRevision]);
  useEffect(() => { void load(); }, [load]);
  useEffect(() => {
    if (!canManageTeam) return;
    const controller = new AbortController();
    setup.existingTeams(projectId, controller.signal)
      .then(setExistingTeams).catch((e) => { if (!controller.signal.aborted) setError(e.message); });
    return () => controller.abort();
  }, [canManageTeam, projectId, setup, workspaceRevision]);
  async function copyTeam() {
    if (!sourceTeam || copyingTeam) return;
    setCopyingTeam(true); setError('');
    try {
      await setup.copyTeam(projectId, sourceTeam);
      setSourceTeam('');
      if (canManage) setOptions(await setup.options(projectId));
      await load(); onChanged();
    } catch (e) { setError((e as Error).message); }
    finally { setCopyingTeam(false); }
  }
  useEffect(() => {
    if (!canManage) return;
    setup.options(projectId).then(setOptions).catch((e) => setError((e as Error).message));
  }, [canManage, projectId, setup, workspaceRevision]);
  const saveAssignments = async () => {
    if (!selectedEmployees.length || reason.trim().length < 5) return;
    setSavingAssignment(true); setError('');
    try {
      await setup.assignEmployees(projectId, selectedTeam ? Number(selectedTeam) : null, selectedEmployees.map((funcionarioId) => ({ funcionarioId })), reason.trim());
      setSelectedEmployees([]); setReason(''); await load();
      const updated = await setup.options(projectId); setOptions(updated); onChanged();
    } catch (e) { setError((e as Error).message); }
    finally { setSavingAssignment(false); }
  };
  const saveWaiver = async (step: StepKey) => {
    const justification = waiverReasons[step]?.trim() || '';
    if (justification.length < 5) return;
    setSavingWaiver(true); setError('');
    try {
      await setup.waive(projectId, step, justification);
      setSummary((current) => current ? {
        ...current,
        etapas: current.etapas.map((item) => item.etapa === step
          ? { ...item, status: 'NAO_SE_APLICA', motivoDispensa: justification }
          : item),
      } : current);
      setOpenWaivers((current) => ({ ...current, [step]: false }));
      setWaiverReasons((current) => ({ ...current, [step]: '' }));
      await load(); onChanged();
    } catch (e) { setError((e as Error).message); }
    finally { setSavingWaiver(false); }
  };
  const statusText = (step: Step) => step.status === 'CONCLUIDA' ? `Concluída · ${step.quantidade} registro(s)` : step.status === 'NAO_SE_APLICA' ? `Não se aplica · ${step.motivoDispensa}` : 'Pendente';
  const mayOpenModule = (step: StepKey) => step === 'equipe' ? canManageTeam : step === 'materiais' ? canManageMaterials : step === 'cronograma' ? canManageSchedule : canManage;
  const pendingRequiredSteps = summary?.etapas.filter(
    (step) => step.etapa !== 'planta2d' && step.status === 'PENDENTE',
  ) ?? [];
  const readyFor3D = !!plan && summary?.etapas.length === 6 && pendingRequiredSteps.length === 0;
  const openModeler = async () => {
    if (!readyFor3D || !plan || openingModel) return;
    setOpeningModel(true); setError('');
    try {
      const name = window.prompt('Nome do novo modelo', plan.name.replace(/\.[^.]+$/, '').slice(0, 100))?.trim();
      if (!name) return;
      const model = await setup.createModel(projectId, name);
      onOpenModeler(projectId, model.id, plan);
    } catch (e) { setError((e as Error).message); }
    finally { setOpeningModel(false); }
  };
  function editSaved(resource: string, row: Record<string, unknown>) {
    return rowOperations(resource, row, role).filter((action) => action.title.startsWith('Editar') || action.title === 'Informar avanço').map((action) => (
      <button key={action.title} className="ws-secondary" onClick={() => onOperation(action)}>{action.title}</button>
    ));
  }
  function createSaved(resource: 'equipes' | 'cronograma') {
    const definition = createOperations[resource];
    onOperation({ ...definition, hidden: { projetoObraId: projectId }, fields: definition.fields.filter((field) => field.name !== 'projetoObraId') });
  }
  return <div className="ws-modal-backdrop ws-setup-backdrop">
    <section className="ws-modal ws-setup-modal" role="dialog" aria-modal="true" aria-labelledby="project-setup-title">
      <header><div><p className="ws-eyebrow">CONFIGURAÇÃO DA OBRA</p><h2 id="project-setup-title">Complete os vínculos operacionais</h2><p>As etapas podem ser concluídas agora ou retomadas depois. Cada alteração é salva no sistema.</p></div><button className="ws-icon-button" onClick={onClose} aria-label="Fechar configuração"><X size={18}/></button></header>
      {error && <div className="ws-alert" role="alert">{error}<button onClick={() => void load()}>Tentar novamente</button></div>}
      {loading && !summary ? <div className="ws-empty" role="status"><RefreshCw className="ws-spin"/>Consultando configurações salvas…</div> : <div className="ws-setup-steps">
        {(summary?.etapas ?? []).map((step) => <article className="ws-setup-step" key={step.etapa}>
          <div className="ws-setup-state">{step.status === 'CONCLUIDA' ? <CheckCircle2 aria-label="Concluída"/> : <Circle aria-label={step.status === 'NAO_SE_APLICA' ? 'Não se aplica' : 'Pendente'}/>}</div>
          <div className="ws-setup-copy"><strong>{labels[step.etapa]}</strong><span>{statusText(step)}</span></div>
          <div className="ws-setup-actions">
            {step.etapa === 'cliente' && role === 'SUPER_ADMIN' ? <><button className="ws-secondary" onClick={() => onNavigate('unidades')}>Unidades <ExternalLink size={14}/></button><button className="ws-secondary" onClick={() => onClientAccess()}>Conceder acesso nesta obra</button></> : step.etapa === 'equipe' && canManageTeam ? <button className="ws-secondary" onClick={() => createSaved('equipes')}>Nova equipe</button> : step.etapa === 'cronograma' && canManageSchedule ? <button className="ws-secondary" onClick={() => createSaved('cronograma')}>Adicionar etapa</button> : destinations[step.etapa] && mayOpenModule(step.etapa) ? <button className="ws-secondary" onClick={() => onNavigate(destinations[step.etapa]!)}>Abrir módulo <ExternalLink size={14}/></button> : !['responsaveis', 'planta2d'].includes(step.etapa) && <span className="ws-help">Conclua com o perfil autorizado</span>}
          </div>
          {step.etapa === 'responsaveis' && <p className="ws-help">O engenheiro responsável já consta no cadastro. Faça novos vínculos pelo RH ou pelo formulário abaixo.</p>}
          {step.etapa === 'equipe' && canManageTeam && <div className="ws-setup-assignment">
            <label>Equipe existente<select value={sourceTeam} onChange={(event) => setSourceTeam(event.target.value)}>
              <option value="">Selecione uma equipe</option>
              {existingTeams.map((team) => <option key={team.id} value={team.id}>{team.nome} — {team.obra}</option>)}
            </select></label>
            <button className="ws-secondary" disabled={!sourceTeam || copyingTeam} onClick={() => void copyTeam()}>Adicionar equipe</button>
            <p className="ws-help">Copia a equipe e o responsável para esta obra. Os funcionários da obra original continuam vinculados a ela.</p>
          </div>}
          {step.etapa === 'equipe' && !!summary?.equipes?.length && <ul className="ws-setup-saved">{summary.equipes.map((team) => <li key={team.id}>{team.nomeEquipe}<div>{editSaved('equipes', team)}</div></li>)}</ul>}
          {step.etapa === 'cronograma' && <div className="ws-setup-assignment">
            <p>Início: {dateLabel(summary?.inicio)} · Entrega prevista: {dateLabel(summary?.entrega)}</p>
            {!!summary?.cronograma?.length && <ul className="ws-setup-saved">{summary.cronograma.map((entry) => <li key={entry.id}><span>{entry.nomeEtapa}: {dateLabel(entry.dataInicioPrevista)} a {dateLabel(entry.dataFimPrevista)}</span><div>{editSaved('cronograma', entry)}</div></li>)}</ul>}
          </div>}
          {step.etapa === 'materiais' && <div className="ws-setup-assignment"><PlannedMaterials materials={materials} projectId={projectId} items={summary?.materiais ?? []} canManage={canManageMaterials} onSaved={() => { void load(); onChanged(); }} /></div>}
          {step.etapa === 'planta2d' && canEditModel && <div className="ws-setup-assignment">
            <label>Adicionar planta PDF ou imagem<input type="file" accept=".pdf,.png,.jpg,.jpeg,.webp" onChange={(event) => {
              const file = event.currentTarget.files?.[0];
              if (!file) return;
              if (file.size === 0 || file.size > 20 * 1024 * 1024 || !/\.(pdf|png|jpe?g|webp)$/i.test(file.name)) {
                setError('Escolha um PDF, PNG, JPEG ou WebP de até 20 MB.');
              } else {
                setError('');
                void onPlanChange(file).catch(() => setError('A planta está disponível nesta sessão, mas não pôde ser salva no navegador.'));
              }
              event.currentTarget.value = '';
            }} /></label>
            {plan && <><p>{plan.name} · rascunho da planta</p><button type="button" className="ws-secondary" onClick={() => void onPlanChange(undefined).catch(() => setError('Não foi possível remover o rascunho salvo.'))}>Remover seleção</button></>}
            {plan && !readyFor3D && <p className="ws-help">Falta concluir: {summary?.etapas.filter((item) => item.etapa !== 'planta2d' && item.status === 'PENDENTE').map((item) => labels[item.etapa]).join(', ')}.</p>}
            <p className="ws-help">Complete as demais etapas ou registre as dispensas aplicáveis. Depois, calibre a planta e confirme as paredes no modelador.</p>
          </div>}
          {step.etapa === 'planta2d' && !!summary?.modelos?.length && <ul className="ws-setup-saved">{summary.modelos.map((model) => <li key={model.id}>{model.nome}{canEditModel && <button className="ws-secondary" onClick={() => onOpenModeler(projectId, model.id)}>Editar planta</button>}</li>)}</ul>}
          {step.etapa === 'cliente' && <p className="ws-help">Vincule a conta do cliente à unidade desta obra para liberar o acompanhamento no portal do cliente.</p>}
          {step.etapa === 'cliente' && !!summary?.clientes?.length && <ul className="ws-setup-saved">{summary.clientes.map((client) => <li key={client.id}>{client.nome} · {client.unidade}<button className="ws-secondary" onClick={() => onClientAccess(client)}>Editar unidade</button></li>)}</ul>}
          {step.etapa === 'responsaveis' && canManage && <div className="ws-setup-assignment">
            {!!options?.funcionarios.some((employee) => employee.vinculado) && <ul className="ws-setup-saved">{options.funcionarios.filter((employee) => employee.vinculado).map((employee) => <li key={employee.id}>{employee.nome} · {options.equipes.find((team) => team.id === employee.equipeId)?.nome ?? 'Sem equipe'}<button className="ws-secondary" onClick={() => { setSelectedEmployees([employee.id]); setSelectedTeam(employee.equipeId ? String(employee.equipeId) : ''); }}>Editar vínculo</button></li>)}</ul>}
            {options?.funcionarios.length ? <>
              <label>Funcionários ativos desta empresa<select multiple size={Math.min(5, options.funcionarios.length)} value={selectedEmployees.map(String)} onChange={(event) => setSelectedEmployees(Array.from(event.currentTarget.selectedOptions, (option) => Number(option.value)))}>{options.funcionarios.map((employee) => <option key={employee.id} value={employee.id}>{employee.nome}</option>)}</select></label>
              <label>Equipe<select value={selectedTeam} onChange={(event) => setSelectedTeam(event.target.value)}><option value="">Sem equipe definida</option>{options.equipes.map((team) => <option key={team.id} value={team.id}>{team.nome}</option>)}</select></label>
              <label>Motivo do vínculo RH<input value={reason} maxLength={500} onChange={(event) => setReason(event.target.value)} placeholder="Ex.: alocação inicial da obra" /></label>
              <button className="ws-secondary" disabled={savingAssignment || !selectedEmployees.length || reason.trim().length < 5} onClick={() => void saveAssignments()}>{savingAssignment ? 'Salvando…' : 'Vincular funcionários'}</button>
            </> : <span className="ws-help">Cadastre funcionários no RH; apenas nomes e IDs necessários à alocação são consultados.</span>}
          </div>}
          {step.status === 'PENDENTE' && waivableSteps.includes(step.etapa) && (step.etapa === 'cliente' ? role === 'SUPER_ADMIN' : canManage) && <div className="ws-setup-waiver">
            {openWaivers[step.etapa] ? <><label>Justificativa para {labels[step.etapa]}<input value={waiverReasons[step.etapa] ?? ''} maxLength={300} onChange={(event) => setWaiverReasons((current) => ({ ...current, [step.etapa]: event.target.value }))} placeholder="Explique por que a etapa não se aplica" /></label><span className="ws-help">A etapa só será dispensada depois de confirmar esta justificativa. Ela permanece aberta mesmo ao abrir outra dispensa.</span><button type="button" className="ws-secondary" disabled={savingWaiver || (waiverReasons[step.etapa] ?? '').trim().length < 5} onClick={() => void saveWaiver(step.etapa)}>{savingWaiver ? 'Salvando…' : 'Confirmar dispensa'}</button><button type="button" className="ws-secondary" onClick={() => setOpenWaivers((current) => ({ ...current, [step.etapa]: false }))}>Cancelar</button></> : <button type="button" className="ws-secondary" onClick={() => setOpenWaivers((current) => ({ ...current, [step.etapa]: true }))}>Marcar como não aplicável</button>}
          </div>}
        </article>)}
        {!summary?.etapas?.length && !loading && <p>Não foi possível carregar as etapas desta obra.</p>}
      </div>}
      <footer className="ws-setup-footer"><span>O estoque começa sem saldo; registre recebimentos no fluxo de movimentação.</span><div>{plan && canEditModel && !readyFor3D && <p className="ws-help" role="status">{!summary ? 'Aguardando o carregamento das etapas.' : pendingRequiredSteps.length ? `Para habilitar o 3D, conclua ou dispense as etapas permitidas. Ainda pendente: ${pendingRequiredSteps.map((step) => labels[step.etapa]).join(', ')}.` : 'Adicione uma planta 2D para preparar o modelo.'}</p>}<button type="button" className="ws-secondary" onClick={() => void load()} disabled={loading}><RefreshCw size={16}/> Atualizar</button><button type="button" className="ws-secondary" onClick={() => { onChanged(); onClose(); }}>Concluir depois</button>{plan && canEditModel && <button type="button" className="ws-primary" disabled={!readyFor3D || openingModel || loading} onClick={() => void openModeler()}>{openingModel ? 'Abrindo…' : 'Concluir e preparar 3D'}</button>}</div></footer>
    </section>
  </div>;
}
