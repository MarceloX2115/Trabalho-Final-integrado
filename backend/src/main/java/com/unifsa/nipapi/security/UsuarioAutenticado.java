package com.unifsa.nipapi.security;

import com.unifsa.nipapi.entity.Perfil;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

public record UsuarioAutenticado(Long id, String email, Perfil perfil) {

    public List<GrantedAuthority> autoridades() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name()));
    }

    public boolean isGestor() {
        return perfil == Perfil.GESTOR;
    }
}
