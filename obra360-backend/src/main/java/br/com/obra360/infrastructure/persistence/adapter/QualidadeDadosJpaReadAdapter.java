package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.DiagnosticoQualidadeDados;
import br.com.obra360.application.port.out.QualidadeDadosReadPort;
import br.com.obra360.domain.entity.*;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;

@Repository
@Transactional(readOnly = true)
public class QualidadeDadosJpaReadAdapter implements QualidadeDadosReadPort {
    private final EntityManager entityManager;

    public QualidadeDadosJpaReadAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public DiagnosticoQualidadeDados diagnosticar(long empresaId) {
        var company = entityManager.find(EmpresaEntity.class, empresaId);
        var definitions = new LinkedHashMap<String, String>();
        definitions.put("usuarios", "from UsuarioEntity e where e.empresaId=:t");
        definitions.put("obras", "from ProjetoObraEntity e where e.empresaId=:t");
        definitions.put("fornecedores", "from FornecedorB2BEntity e where e.empresaId=:t");
        definitions.put("materiais", "from ItemEstoqueEntity e where e.empresaId=:t");
        definitions.put("contratos", "from ContratoServicoEntity e where e.empresaId=:t");
        definitions.put("funcionarios", "from RhFuncionarioEntity e where e.empresaId=:t");
        definitions.put("modelos", "from ModeloObraEntity e where e.empresaId=:t");
        definitions.put("documentosRH", "from RhDocumentoEntity e where e.empresaId=:t");
        definitions.put("vinculosExternos", "from AcessoExternoEntity e where e.empresaId=:t");
        definitions.put("folhas", "from RhFolhaEntity e where e.empresaId=:t");
        Map<String, Long> counts = new LinkedHashMap<>();
        definitions.forEach((key, from) -> counts.put(key, count(from, empresaId)));

        List<DiagnosticoQualidadeDados.Alerta> alerts = new ArrayList<>();
        if ("HOMOLOGACAO".equals(company.getAmbienteDados())) alerts.add(alert("BASE_DE_TESTE", 1, "Base de homologação: os cadastros não representam fatos empresariais reais e não devem ser usados como produção."));
        if (counts.get("obras") == 0) alerts.add(alert("SEM_OBRAS", 0, "Nenhuma obra cadastrada. A operação ainda não pode ser homologada com dados de uma obra."));
        if (counts.get("usuarios") < 2) alerts.add(alert("USUARIOS_INSUFICIENTES", counts.get("usuarios"), "Cadastre os responsáveis e valide seus acessos; apenas o administrador não comprova os fluxos por perfil."));
        if (counts.get("fornecedores") == 0) alerts.add(alert("SEM_FORNECEDORES", 0, "Catálogo de fornecedores vazio."));
        if (counts.get("funcionarios") == 0) alerts.add(alert("SEM_FUNCIONARIOS", 0, "RH ainda sem funcionários cadastrados."));

        long invalid = count("from ItemEstoqueEntity e where e.empresaId=:t and not exists (select p.id from ProjetoObraEntity p where p.id=e.projetoObraId and p.empresaId=:t)", empresaId);
        if (invalid > 0) alerts.add(alert("MATERIAL_OBRA_INVALIDA", invalid, "Materiais com vínculo de obra inconsistente. Corrija a origem antes de movimentar."));
        invalid = count("from RhFuncionarioEntity e where e.empresaId=:t and (not exists (select d.id from RhEstruturaEntity d where d.id=e.departamentoId and d.empresaId=:t and d.tipo='DEPARTAMENTO') or not exists(select c.id from RhEstruturaEntity c where c.id=e.cargoId and c.empresaId=:t and c.departamentoId=e.departamentoId and c.tipo='CARGO'))", empresaId);
        if (invalid > 0) alerts.add(alert("RH_ESTRUTURA_INVALIDA", invalid, "Funcionários com departamento/cargo incompatíveis."));
        long noCost = count("from ItemEstoqueEntity e where e.empresaId=:t and e.custoUnitarioMedio=0", empresaId);
        if (noCost > 0) alerts.add(alert("CUSTO_ZERO_REVISAR", noCost, "Materiais com custo zero: confirme se o valor é intencional antes de avaliar custos de consumo."));
        var cnpj = company.getCnpj();
        if (cnpj == null || cnpj.chars().distinct().count() == 1) alerts.add(alert("IDENTIFICACAO_EMPRESA_REVISAR", 1, "Identificador da empresa ausente ou de teste. Nenhuma consulta cadastral oficial foi realizada."));
        Map<String, Long> profiles = new TreeMap<>();
        entityManager.createQuery("select e.perfil,count(e) from UsuarioEntity e where e.empresaId=:t and e.ativo=true group by e.perfil", Object[].class)
            .setParameter("t", empresaId).getResultList().forEach(row -> profiles.put((String) row[0], (Long) row[1]));
        return new DiagnosticoQualidadeDados(OffsetDateTime.now(), company.getAmbienteDados(), counts, profiles, alerts, false,
            "Conferência estrutural do banco da empresa. Não comprova identidade cadastral, vínculos trabalhistas ou aceite humano da operação.");
    }

    private long count(String from, long empresaId) {
        return entityManager.createQuery("select count(e) " + from, Long.class).setParameter("t", empresaId).getSingleResult();
    }

    private DiagnosticoQualidadeDados.Alerta alert(String code, long number, String text) {
        return new DiagnosticoQualidadeDados.Alerta(code, number, text);
    }
}
