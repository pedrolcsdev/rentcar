package com.pedrolcs.rentcar.modules.reserva.service;

import com.pedrolcs.rentcar.modules.reserva.dto.ReservaRequestDto;
import com.pedrolcs.rentcar.modules.reserva.dto.ReservaResponseDto;
import com.pedrolcs.rentcar.modules.reserva.enums.StatusReserva;
import com.pedrolcs.rentcar.modules.reserva.model.Reserva;
import com.pedrolcs.rentcar.modules.reserva.repository.ReservaRepository;
import com.pedrolcs.rentcar.modules.usuario.enums.PerfilUsuario;
import com.pedrolcs.rentcar.modules.usuario.model.Usuario;
import com.pedrolcs.rentcar.modules.usuario.repository.UsuarioRepository;
import com.pedrolcs.rentcar.modules.veiculo.model.Veiculo;
import com.pedrolcs.rentcar.modules.veiculo.service.VeiculoService;
import com.pedrolcs.rentcar.security.UsuarioAutenticado;

import jakarta.persistence.EntityManager;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservaService {
    private final ReservaRepository reservas;
    private final EntityManager entityManager;
    private final UsuarioRepository usuarios;
    private final VeiculoService veiculos;

    private ReservaResponseDto response(Reserva r) {
        return new ReservaResponseDto(
                r.getId(),
                r.getUsuario().getId(),
                r.getVeiculo().getId(),
                r.getDataInicio(),
                r.getDataFim(),
                r.getValorDiaria(),
                r.getValorTotal(),
                r.getStatus(),
                r.getDataCriacao(),
                r.getUsuario().getNome(),
                r.getVeiculo().getMarca(),
                r.getVeiculo().getModelo());
    }

    private Usuario usuario(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
    }

    private Reserva reserva(Long id, UsuarioAutenticado autor) {
        return (autor.admin() ? reservas.findById(id) : reservas.findByIdAndUsuarioId(id, autor.id()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserva não encontrada"));
    }

    @Transactional
    public ReservaResponseDto criar(ReservaRequestDto request, Long usuarioId) {
        Usuario u = usuario(usuarioId);
        if (u.getPerfil() != PerfilUsuario.CLIENTE)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Usuário deve ser cliente");
        VeiculoService.validarDatas(request.dataInicio(), request.dataFim());
        Veiculo v = veiculos.bloquear(request.veiculoId());
        if (!v.getAtivo()
                || reservas.existsByVeiculoIdAndStatusAndDataInicioLessThanAndDataFimGreaterThan(
                        v.getId(), StatusReserva.CONFIRMADA, request.dataFim(), request.dataInicio()))
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Veículo indisponível no período");
        Reserva r = new Reserva();
        r.setUsuario(u);
        r.setVeiculo(v);
        r.setDataInicio(request.dataInicio());
        r.setDataFim(request.dataFim());
        r.setValorDiaria(v.getValorDiaria());
        r.setValorTotal(v.getValorDiaria().multiply(
                BigDecimal.valueOf(ChronoUnit.DAYS.between(request.dataInicio(), request.dataFim()))));
        r.setStatus(StatusReserva.CONFIRMADA);
        r.setDataCriacao(LocalDateTime.now());
        return response(reservas.saveAndFlush(r));
    }

    @Transactional(readOnly = true)
    public List<ReservaResponseDto> listar() {
        return reservas.findAll().stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public ReservaResponseDto buscar(Long id, UsuarioAutenticado autor) {
        return response(reserva(id, autor));
    }

    @Transactional(readOnly = true)
    public List<ReservaResponseDto> porUsuario(Long id, UsuarioAutenticado autor) {
        if (!autor.admin() && !autor.id().equals(id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Operação não permitida");
        }
        if (autor.admin()) {
            usuario(id);
        }
        return reservas.findByUsuarioId(id).stream().map(this::response).toList();
    }

    @Transactional
    public ReservaResponseDto cancelar(Long id, UsuarioAutenticado autor) {
        Reserva r = reserva(id, autor);
        veiculos.bloquear(r.getVeiculo().getId());
        entityManager.refresh(r);
        if (r.getStatus() == StatusReserva.CANCELADA)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reserva já cancelada");
        r.setStatus(StatusReserva.CANCELADA);
        return response(r);
    }
}
