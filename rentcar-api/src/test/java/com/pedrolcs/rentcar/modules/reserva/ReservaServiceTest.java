package com.pedrolcs.rentcar.modules.reserva;
import com.pedrolcs.rentcar.modules.reserva.service.ReservaService;
import com.pedrolcs.rentcar.modules.reserva.repository.ReservaRepository;
import com.pedrolcs.rentcar.modules.reserva.enums.StatusReserva;
import com.pedrolcs.rentcar.modules.reserva.model.Reserva;
import com.pedrolcs.rentcar.modules.veiculo.service.VeiculoService;
import com.pedrolcs.rentcar.modules.veiculo.model.Veiculo;
import com.pedrolcs.rentcar.modules.usuario.repository.UsuarioRepository;
import com.pedrolcs.rentcar.modules.usuario.enums.PerfilUsuario;
import com.pedrolcs.rentcar.modules.usuario.model.Usuario;
import com.pedrolcs.rentcar.modules.reserva.dto.ReservaRequestDto;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReservaServiceTest {
    @Test void calculaDiariasERejeitaConflito() {
        var reservas = mock(ReservaRepository.class);
        var usuarios = mock(UsuarioRepository.class);
        var veiculos = mock(VeiculoService.class);
        var service = new ReservaService(reservas, mock(EntityManager.class), usuarios, veiculos);
        var usuario = new Usuario(); usuario.setId(1L); usuario.setPerfil(PerfilUsuario.CLIENTE);
        var veiculo = new Veiculo(); veiculo.setId(2L); veiculo.setValorDiaria(new BigDecimal("100.00"));
        when(usuarios.findById(1L)).thenReturn(Optional.of(usuario));
        when(veiculos.bloquear(2L)).thenReturn(veiculo);
        when(reservas.saveAndFlush(any(Reserva.class))).thenAnswer(i -> i.getArgument(0));
        var inicio = LocalDate.now().plusDays(1); var fim = inicio.plusDays(5);
        var pedido = new ReservaRequestDto(2L, inicio, fim);
        assertEquals(new BigDecimal("500.00"), service.criar(pedido, 1L).valorTotal());
        when(reservas.existsByVeiculoIdAndStatusAndDataInicioLessThanAndDataFimGreaterThan(2L, StatusReserva.CONFIRMADA, fim, inicio)).thenReturn(true);
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> service.criar(pedido, 1L)).getStatusCode().value());
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.criar(new ReservaRequestDto(2L, fim, inicio), 1L)).getStatusCode().value());
    }
}
