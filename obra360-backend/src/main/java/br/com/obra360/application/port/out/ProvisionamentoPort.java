package br.com.obra360.application.port.out;

public interface ProvisionamentoPort {
    record Limites(int usuarios, int projetos, int modelos) {}
    record NovaEmpresa(String nome, String razaoSocial, String cnpj, String ambiente,
        String administrador, String email, String senha, Limites limites) {
        @Override
        public String toString() {
            return "NovaEmpresa";
        }
    }

    Long criar(NovaEmpresa empresa);
    void ajustarLicenca(Long empresaId, Limites limites, String plano);
}
