package com.unifsa.nipapi.security;

import com.unifsa.nipapi.entity.Perfil;
import com.unifsa.nipapi.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_PERFIL = "perfil";

    private final SecretKey chaveAssinatura;
    private final long expiracaoEmMilissegundos;

    public JwtService(@Value("${jwt.secret}") String segredoEmBase64,
                      @Value("${jwt.expiration}") long expiracaoEmMilissegundos) {
        this.chaveAssinatura = Keys.hmacShaKeyFor(Decoders.BASE64.decode(segredoEmBase64));
        this.expiracaoEmMilissegundos = expiracaoEmMilissegundos;
    }

    public String gerarToken(Usuario usuario) {
        Date emitidoEm = new Date();
        return Jwts.builder()
                .subject(usuario.getId().toString())
                .claim(CLAIM_EMAIL, usuario.getEmail())
                .claim(CLAIM_PERFIL, usuario.getPerfil().name())
                .issuedAt(emitidoEm)
                .expiration(new Date(emitidoEm.getTime() + expiracaoEmMilissegundos))
                .signWith(chaveAssinatura)
                .compact();
    }

    public UsuarioAutenticado validarToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(chaveAssinatura)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return new UsuarioAutenticado(
                Long.valueOf(claims.getSubject()),
                claims.get(CLAIM_EMAIL, String.class),
                Perfil.valueOf(claims.get(CLAIM_PERFIL, String.class))
        );
    }

    public long getExpiracaoEmSegundos() {
        return expiracaoEmMilissegundos / 1000;
    }
}
