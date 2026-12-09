package com.pedrolcs.rentcar.modules.usuario.dto;

import com.pedrolcs.rentcar.modules.usuario.enums.PerfilUsuario;
import jakarta.validation.constraints.NotNull;

public record AlterarPerfilRequestDto(@NotNull PerfilUsuario perfil) {
}
