package com.unifsa.nipapi.repository;

import com.unifsa.nipapi.entity.RegistroOperacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RegistroOperacaoRepository extends JpaRepository<RegistroOperacao, Long>, JpaSpecificationExecutor<RegistroOperacao> {

    @Override
    @EntityGraph(attributePaths = "usuario")
    Page<RegistroOperacao> findAll(Specification<RegistroOperacao> especificacao, Pageable paginacao);
}
