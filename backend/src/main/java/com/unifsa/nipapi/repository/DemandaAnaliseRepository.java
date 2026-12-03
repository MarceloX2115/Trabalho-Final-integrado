package com.unifsa.nipapi.repository;

import com.unifsa.nipapi.entity.DemandaAnalise;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DemandaAnaliseRepository extends JpaRepository<DemandaAnalise, Long> {

    @EntityGraph(attributePaths = "usuario")
    List<DemandaAnalise> findAllByExcluidaEmIsNullOrderByCriadoEmDesc();

    @EntityGraph(attributePaths = "usuario")
    List<DemandaAnalise> findAllByUsuarioIdAndExcluidaEmIsNullOrderByCriadoEmDesc(Long usuarioId);

    @EntityGraph(attributePaths = "usuario")
    Optional<DemandaAnalise> findWithUsuarioByIdAndExcluidaEmIsNull(Long id);
}
