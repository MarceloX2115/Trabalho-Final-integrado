package com.unifsa.nipapi.repository;

import com.unifsa.nipapi.entity.PedidoRevisao;
import com.unifsa.nipapi.entity.StatusPedidoRevisao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PedidoRevisaoRepository extends JpaRepository<PedidoRevisao, Long> {

    boolean existsByPredicaoIdAndStatus(Long predicaoId, StatusPedidoRevisao status);

    @EntityGraph(attributePaths = {"usuario", "decididoPor", "predicao"})
    List<PedidoRevisao> findAllByPredicaoIdOrderByDataSolicitacaoDesc(Long predicaoId);

    @EntityGraph(attributePaths = {"usuario", "decididoPor", "predicao", "predicao.demanda"})
    Optional<PedidoRevisao> findWithRelacionamentosById(Long id);

    @EntityGraph(attributePaths = {"usuario", "decididoPor", "predicao"})
    List<PedidoRevisao> findAllByPredicaoIdInOrderByDataSolicitacaoDesc(Collection<Long> predicaoIds);
}
