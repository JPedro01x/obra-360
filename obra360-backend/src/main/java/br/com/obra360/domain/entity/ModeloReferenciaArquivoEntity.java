package br.com.obra360.domain.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "modelo_referencia_arquivo")
@Immutable
@Getter
@Setter
@NoArgsConstructor
public class ModeloReferenciaArquivoEntity {
    @Id
    @Column(name = "referencia_id")
    private Long referenciaId;

    @JsonIgnore
    @Column(name = "conteudo", nullable = false, columnDefinition = "bytea")
    private byte[] conteudo;
}
