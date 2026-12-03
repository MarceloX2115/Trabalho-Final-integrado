package com.unifsa.nipapi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "demanda_analise")
@Getter
@Setter
@NoArgsConstructor
public class DemandaAnalise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 150)
    private String assunto;

    @Column(name = "natureza_nip", nullable = false, length = 60)
    private String naturezaNip;

    @Column(name = "tipo_plano", nullable = false, length = 60)
    private String tipoPlano;

    @Column(name = "registro_operadora", nullable = false, length = 6)
    private String registroOperadora;

    @Column(nullable = false, length = 2)
    private String uf;

    @Column(name = "data_abertura", nullable = false)
    private LocalDate dataAbertura;

    @Column(name = "forma_contato_ans", length = 100)
    private String formaContatoAns;

    @Column(name = "modalidade_operadora", length = 100)
    private String modalidadeOperadora;

    @Column(name = "epoca_adesao_plano", length = 100)
    private String epocaAdesaoPlano;

    @Column(name = "tipos_coberturas_contratadas", length = 100)
    private String tiposCoberturasContratadas;

    @Column(name = "uf_local_atendimento", length = 2)
    private String ufLocalAtendimento;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    @Column(name = "excluida_em")
    private LocalDateTime excluidaEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "excluida_por_id")
    private Usuario excluidaPor;

    @OneToMany(mappedBy = "demanda")
    @OrderBy("dataHora DESC")
    private List<Predicao> predicoes = new ArrayList<>();

    @PrePersist
    void preencherDatas() {
        criadoEm = LocalDateTime.now();
        atualizadoEm = criadoEm;
    }

    @PreUpdate
    void atualizarData() {
        atualizadoEm = LocalDateTime.now();
    }
}
