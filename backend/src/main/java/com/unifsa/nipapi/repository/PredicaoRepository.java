package com.unifsa.nipapi.repository;

import com.unifsa.nipapi.entity.Predicao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PredicaoRepository extends JpaRepository<Predicao, Long> {

    long countByDemandaId(Long demandaId);
}
