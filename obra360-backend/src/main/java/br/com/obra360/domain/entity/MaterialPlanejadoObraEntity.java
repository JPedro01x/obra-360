package br.com.obra360.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import java.math.BigDecimal;

@Entity
@Table(name="material_planejado_obra")
@Getter
public class MaterialPlanejadoObraEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(name="projeto_obra_id", nullable=false)
    private Long projetoObraId;
    @Column(nullable=false, length=120)
    private String nome;
    @Column(nullable=false, precision=15, scale=3)
    private BigDecimal quantidade;
    @Column(nullable=false, length=24)
    private String unidade;

    protected MaterialPlanejadoObraEntity() {}

    public MaterialPlanejadoObraEntity(Long projetoObraId, String nome, BigDecimal quantidade, String unidade) {
        this.projetoObraId = projetoObraId;
        atualizar(nome, quantidade, unidade);
    }

    public void atualizar(String nome, BigDecimal quantidade, String unidade) {
        this.nome = nome;
        this.quantidade = quantidade;
        this.unidade = unidade;
    }
}
