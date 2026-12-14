package com.pedrolcs.rentcar.modules.usuario.dto;

import java.time.Instant;

public record LoginResponseDto(String token, Instant expiraEm, UsuarioResponseDto usuario) {}
