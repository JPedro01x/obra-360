package br.com.obra360.domain.repository;

import br.com.obra360.domain.entity.LogAuditoriaEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface LogAuditoriaRepository extends JpaRepository<LogAuditoriaEntity, Long> {
    List<LogAuditoriaEntity> findByProjetadoMongodbFalseAndEmpresaIdIsNotNullOrderById(Pageable pageable);

    @Modifying
    @Transactional
    @Query("update LogAuditoriaEntity e set e.projetadoMongodb=true where e.id in :ids")
    void marcarProjetados(List<Long> ids);
    List<LogAuditoriaEntity> findByEmpresaId(Long empresaId);
    List<LogAuditoriaEntity> findByUsuarioId(Long usuarioId);
}
