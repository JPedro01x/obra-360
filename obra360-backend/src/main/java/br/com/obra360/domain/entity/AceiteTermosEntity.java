package br.com.obra360.domain.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "aceite_termos", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "versao"}))
public class AceiteTermosEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;
    @Column(nullable = false, length = 20)
    private String versao;
    @Column(name = "aceito_em", nullable = false)
    private OffsetDateTime aceitoEm;
    @Column(name = "marketing_em")
    private OffsetDateTime marketingEm;

    protected AceiteTermosEntity() {}

    public AceiteTermosEntity(Long usuarioId, String versao) {
        this.usuarioId = usuarioId;
        this.versao = versao;
        this.aceitoEm = OffsetDateTime.now();
    }

    public boolean aceitaMarketing() { return marketingEm != null; }

    public void definirMarketing(boolean aceito) {
        if (aceito && marketingEm == null) marketingEm = OffsetDateTime.now();
        if (!aceito) marketingEm = null;
    }
}
