package com.pedrolcs.rentcar.modules.reserva.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.*;

import java.time.*;

@JsonIgnoreProperties("usuarioId")
public record ReservaRequestDto(
        @NotNull Long veiculoId,
        @NotNull LocalDate dataInicio,
        @NotNull LocalDate dataFim) {
}
