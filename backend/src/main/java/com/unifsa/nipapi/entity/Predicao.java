package com.unifsa.nipapi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "predicao")
@Getter
@Setter
@NoArgsConstructor
public class Predicao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "demanda_id", nullable = false, updatable = false)
    private DemandaAnalise demanda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60, updatable = false)
    private ResultadoPredicao resultado;

    @Column(nullable = false, precision = 5, scale = 4, updatable = false)
    private BigDecimal probabilidade;

    @Column(name = "faixa_risco", nullable = false, length = 20, updatable = false)
    private String faixaRisco;

    @Column(name = "principais_fatores", columnDefinition = "TEXT", updatable = false)
    private String principaisFatores;

    @Column(name = "versao_modelo", nullable = false, length = 40, updatable = false)
    private String versaoModelo;

    @Column(name = "data_hora", nullable = false, updatable = false)
    private LocalDateTime dataHora;

    @OneToMany(mappedBy = "predicao")
    private List<PedidoRevisao> pedidosRevisao = new ArrayList<>();

    @PrePersist
    void preencherDataHora() {
        dataHora = LocalDateTime.now();
    }
}
