package com.unifsa.nipapi.repository;

import com.unifsa.nipapi.entity.Predicao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface PredicaoRepository extends JpaRepository<Predicao, Long>, JpaSpecificationExecutor<Predicao> {

    boolean existsByDemandaId(Long demandaId);

    @EntityGraph(attributePaths = "usuario")
    List<Predicao> findAllByDemandaIdOrderByDataHoraDesc(Long demandaId);

    @EntityGraph(attributePaths = "usuario")
    List<Predicao> findAllByUsuarioIdOrderByDataHoraDesc(Long usuarioId);

    @EntityGraph(attributePaths = {"demanda", "demanda.usuario"})
    Optional<Predicao> findWithDemandaById(Long id);

    @Override
    @EntityGraph(attributePaths = {"usuario", "demanda"})
    Page<Predicao> findAll(Specification<Predicao> especificacao, Pageable paginacao);

    @Override
    @EntityGraph(attributePaths = {"usuario", "demanda"})
    List<Predicao> findAll(Specification<Predicao> especificacao, Sort ordenacao);
}
