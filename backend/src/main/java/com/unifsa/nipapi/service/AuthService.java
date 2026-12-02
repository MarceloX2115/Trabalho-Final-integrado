package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.LoginRequest;
import com.unifsa.nipapi.dto.LoginResponse;
import com.unifsa.nipapi.dto.RegistroRequest;
import com.unifsa.nipapi.dto.UsuarioResponse;
import com.unifsa.nipapi.entity.Usuario;
import com.unifsa.nipapi.exception.ConflitoException;
import com.unifsa.nipapi.exception.CredenciaisInvalidasException;
import com.unifsa.nipapi.repository.UsuarioRepository;
import com.unifsa.nipapi.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String TIPO_TOKEN = "Bearer";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public UsuarioResponse registrar(RegistroRequest dados) {
        String email = normalizarEmail(dados.email());
        if (usuarioRepository.existsByEmail(email)) {
            throw new ConflitoException("Já existe um usuário cadastrado com este e-mail");
        }
        Usuario usuario = new Usuario();
        usuario.setNome(dados.nome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(dados.senha()));
        usuario.setPerfil(dados.perfil());
        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest dados) {
        Usuario usuario = usuarioRepository.findByEmail(normalizarEmail(dados.email()))
                .filter(Usuario::isAtivo)
                .filter(encontrado -> passwordEncoder.matches(dados.senha(), encontrado.getSenhaHash()))
                .orElseThrow(CredenciaisInvalidasException::new);
        return new LoginResponse(
                jwtService.gerarToken(usuario),
                TIPO_TOKEN,
                jwtService.getExpiracaoEmSegundos(),
                UsuarioResponse.de(usuario)
        );
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
