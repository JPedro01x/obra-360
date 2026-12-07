// The integrated and role suites address this isolated API directly.
export function integratedApiPort() {
  const port = Number(process.env.OBRA360_INTEGRATED_API_PORT ?? 8081);
  if (!Number.isInteger(port) || port < 1024 || port > 65535) {
    throw new Error('Porta inválida em OBRA360_INTEGRATED_API_PORT.');
  }
  return port;
}
