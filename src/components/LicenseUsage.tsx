import React, { useEffect, useState } from 'react';
import type { LicenseUsagePort, LicenseUsageSnapshot } from '../application/licensing/LicenseUsagePort';
import { useWorkspaceRefresh } from '../hooks/useWorkspaceRefresh';
export function LicenseUsage({ license }: { license: LicenseUsagePort }) {
  const workspaceRevision = useWorkspaceRefresh();
  const [data, setData] = useState<LicenseUsageSnapshot>(),
    [error, setError] = useState('');
  useEffect(() => {
    const controller = new AbortController();
    setError('');
    license.usage(controller.signal)
      .then((result) => { if (!controller.signal.aborted) setData(result); })
      .catch((failure: Error) => { if (!controller.signal.aborted) setError(failure.message); });
    return () => controller.abort();
  }, [license, workspaceRevision]);
  return (
    <section>
      <h2>Plano e utilização</h2>
      {error && <p role="status">{error}</p>}
      {data && (
        <>
          <p>
            Plano: {data.plano}. Contratação e cobrança administradas pelo operador, sem pagamento
            automático nesta versão.
          </p>
          <ul>
            <li>
              Usuários ativos: {data.usuariosAtivos}; convites reservados: {data.convitesPendentes};
              limite: {data.limiteUsuarios}.
            </li>
            <li>
              Obras: {data.projetos} de {data.limiteProjetos}.
            </li>
            <li>
              Modelos, incluindo arquivados: {data.modelos} de {data.limiteModelos}.
            </li>
          </ul>
          <p>Para ajustar limites, registre uma solicitação abaixo.</p>
        </>
      )}
    </section>
  );
}
