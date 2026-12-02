package com.unifsa.nipapi.repository;

import com.unifsa.nipapi.entity.Predicao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PredicaoRepository extends JpaRepository<Predicao, Long> {

    long countByDemandaId(Long demandaId);

    @EntityGraph(attributePaths = "usuario")
    List<Predicao> findAllByDemandaIdOrderByDataHoraDesc(Long demandaId);

    @EntityGraph(attributePaths = "usuario")
    List<Predicao> findAllByUsuarioIdOrderByDataHoraDesc(Long usuarioId);
}
