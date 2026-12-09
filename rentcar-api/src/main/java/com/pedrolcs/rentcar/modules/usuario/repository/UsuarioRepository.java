package com.pedrolcs.rentcar.modules.usuario.repository;

import com.pedrolcs.rentcar.modules.usuario.model.Usuario;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    java.util.List<Usuario> findByEmailIgnoreCase(String email);

}
