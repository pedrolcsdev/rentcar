package com.pedrolcs.rentcar.modules.reserva.repository;

import com.pedrolcs.rentcar.modules.reserva.enums.StatusReserva;
import com.pedrolcs.rentcar.modules.reserva.model.Reserva;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    boolean existsByVeiculoIdAndStatusAndDataInicioLessThanAndDataFimGreaterThan(
            Long veiculoId, StatusReserva status, LocalDate fim, LocalDate inicio);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"usuario", "veiculo"})
    List<Reserva> findAll();

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"usuario", "veiculo"})
    List<Reserva> findByUsuarioId(Long usuarioId);

    Optional<Reserva> findByIdAndUsuarioId(Long id, Long usuarioId);

    List<Reserva> findByVeiculoIdAndStatusAndDataInicioLessThanAndDataFimGreaterThan(
            Long veiculoId, StatusReserva status, LocalDate fim, LocalDate inicio);
}
