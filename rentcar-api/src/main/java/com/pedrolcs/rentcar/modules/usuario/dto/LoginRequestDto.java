package com.pedrolcs.rentcar.modules.usuario.dto;

import jakarta.validation.constraints.*;

public record LoginRequestDto(@NotBlank @Email String email, @NotBlank String senha) {}
