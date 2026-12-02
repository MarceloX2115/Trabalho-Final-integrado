package com.unifsa.nipapi.dto;

import com.unifsa.nipapi.entity.Perfil;
import com.unifsa.nipapi.entity.Usuario;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        Perfil perfil
) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPerfil());
    }
}
