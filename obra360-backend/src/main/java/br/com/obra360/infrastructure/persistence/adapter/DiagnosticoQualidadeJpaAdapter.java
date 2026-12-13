package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.DiagnosticoQualidadePort;
import br.com.obra360.domain.entity.EmpresaEntity;
import jakarta.persistence.EntityManager;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class DiagnosticoQualidadeJpaAdapter implements DiagnosticoQualidadePort {
    private static final Map<String, String> CONTAGENS = Map.of(
            "usuarios", "from UsuarioEntity e where e.empresaId=:empresa",
            "obras", "from ProjetoObraEntity e where e.empresaId=:empresa",
            "fornecedores", "from FornecedorB2BEntity e where e.empresaId=:empresa",
            "materiais", "from ItemEstoqueEntity e where e.empresaId=:empresa",
            "contratos", "from ContratoServicoEntity e where e.empresaId=:empresa",
            "funcionarios", "from RhFuncionarioEntity e where e.empresaId=:empresa",
            "modelos", "from ModeloObraEntity e where e.empresaId=:empresa",
            "documentosRH", "from RhDocumentoEntity e where e.empresaId=:empresa",
            "vinculosExternos", "from AcessoExternoEntity e where e.empresaId=:empresa",
            "folhas", "from RhFolhaEntity e where e.empresaId=:empresa");
    private final EntityManager em;

    @Override
    @Transactional(readOnly = true)
    public Optional<Dados> consultar(Long empresaId) {
        var company = em.find(EmpresaEntity.class, empresaId);
        if (company == null) return Optional.empty();
        Map<String, Long> counts = new LinkedHashMap<>();
        CONTAGENS.forEach((key, from) -> counts.put(key, em.createQuery("select count(e) " + from, Long.class)
                .setParameter("empresa", empresaId).getSingleResult()));
        var profiles = new java.util.TreeMap<String, Long>();
        em.createQuery("select e.perfil,count(e) from UsuarioEntity e where e.empresaId=:empresa and e.ativo=true group by e.perfil", Object[].class)
                .setParameter("empresa", empresaId).getResultList().forEach(row -> profiles.put((String) row[0], (Long) row[1]));
        long invalidMaterialLinks = count("from ItemEstoqueEntity e where e.empresaId=:empresa and not exists (select p.id from ProjetoObraEntity p where p.id=e.projetoObraId and p.empresaId=:empresa)", empresaId);
        long invalidHrStructure = count("from RhFuncionarioEntity e where e.empresaId=:empresa and (not exists (select d.id from RhEstruturaEntity d where d.id=e.departamentoId and d.empresaId=:empresa and d.tipo='DEPARTAMENTO') or not exists(select c.id from RhEstruturaEntity c where c.id=e.cargoId and c.empresaId=:empresa and c.departamentoId=e.departamentoId and c.tipo='CARGO'))", empresaId);
        long noCost = count("from ItemEstoqueEntity e where e.empresaId=:empresa and e.custoUnitarioMedio=0", empresaId);
        return Optional.of(new Dados(company.getAmbienteDados(), company.getCnpj(), Map.copyOf(counts), Map.copyOf(profiles),
                invalidMaterialLinks, invalidHrStructure, noCost));
    }

    private long count(String from, Long empresaId) {
        return em.createQuery("select count(e) " + from, Long.class).setParameter("empresa", empresaId).getSingleResult();
    }
}
