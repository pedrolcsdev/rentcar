package com.pedrolcs.rentcar.modules.usuario.repository;

import com.pedrolcs.rentcar.modules.usuario.enums.PerfilUsuario;
import com.pedrolcs.rentcar.modules.usuario.model.Usuario;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    List<Usuario> findByEmailIgnoreCase(String email);
    long countByPerfil(PerfilUsuario perfil);
}
