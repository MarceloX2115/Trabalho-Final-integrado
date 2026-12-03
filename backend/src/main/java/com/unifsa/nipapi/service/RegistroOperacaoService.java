package com.unifsa.nipapi.service;

import com.unifsa.nipapi.entity.EntidadeAuditada;
import com.unifsa.nipapi.entity.RegistroOperacao;
import com.unifsa.nipapi.entity.TipoOperacao;
import com.unifsa.nipapi.repository.RegistroOperacaoRepository;
import com.unifsa.nipapi.repository.UsuarioRepository;
import com.unifsa.nipapi.security.UsuarioAutenticado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegistroOperacaoService {

    private final RegistroOperacaoRepository registroOperacaoRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public void registrar(UsuarioAutenticado usuarioAutenticado, TipoOperacao operacao, EntidadeAuditada entidade, Long entidadeId) {
        RegistroOperacao registro = new RegistroOperacao();
        registro.setUsuario(usuarioRepository.getReferenceById(usuarioAutenticado.id()));
        registro.setOperacao(operacao);
        registro.setEntidade(entidade);
        registro.setEntidadeId(entidadeId);
        registroOperacaoRepository.save(registro);
    }
}
