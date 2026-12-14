package com.pedrolcs.rentcar.modules.usuario.dto;

import jakarta.validation.constraints.*;

public record LoginRequestDto(@NotBlank @Email @Size(max = 255) String email,
                              @NotBlank @Size(max = 255) String senha) {}
