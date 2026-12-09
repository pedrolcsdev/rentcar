package com.pedrolcs.rentcar.modules.veiculo.service;

import com.pedrolcs.rentcar.modules.categoria.repository.CategoriaRepository;
import com.pedrolcs.rentcar.modules.reserva.enums.StatusReserva;
import com.pedrolcs.rentcar.modules.reserva.repository.ReservaRepository;
import com.pedrolcs.rentcar.modules.veiculo.dto.VeiculoRequestDto;
import com.pedrolcs.rentcar.modules.veiculo.dto.VeiculoResponseDto;
import com.pedrolcs.rentcar.modules.veiculo.model.Veiculo;
import com.pedrolcs.rentcar.modules.veiculo.repository.VeiculoRepository;

import jakarta.validation.constraints.*;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VeiculoService {
    private final VeiculoRepository veiculos;
    private final CategoriaRepository categorias;
    private final ReservaRepository reservas;

    private VeiculoResponseDto response(Veiculo v) {
        return new VeiculoResponseDto(
                v.getId(),
                v.getMarca(),
                v.getModelo(),
                v.getAno(),
                v.getPlaca(),
                v.getDescricao(),
                v.getValorDiaria(),
                v.getImagemUrl(),
                v.getAtivo(),
                v.getCategoria().getId());
    }

    public static void validarDatas(LocalDate inicio, LocalDate fim) {
        if (inicio == null
                || fim == null
                || inicio.isBefore(LocalDate.now())
                || !fim.isAfter(inicio))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Período inválido");
    }

    public Veiculo bloquear(Long id) {
        return veiculos.bloquear(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Veículo não encontrado"));
    }

    private Veiculo entidade(Long id) {
        return veiculos.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Veículo não encontrado"));
    }

    private boolean disponivel(Veiculo v, LocalDate inicio, LocalDate fim) {
        return v.getAtivo()
                && !reservas.existsByVeiculoIdAndStatusAndDataInicioLessThanAndDataFimGreaterThan(
                        v.getId(), StatusReserva.CONFIRMADA, fim, inicio);
    }

    @Transactional(readOnly = true)
    public boolean disponivel(Long id, LocalDate inicio, LocalDate fim) {
        validarDatas(inicio, fim);
        return disponivel(entidade(id), inicio, fim);
    }

    @Transactional(readOnly = true)
    public VeiculoResponseDto buscar(Long id) {
        return response(entidade(id));
    }

    @Transactional(readOnly = true)
    public List<VeiculoResponseDto> listar(
            Long categoriaId, Boolean ativo, LocalDate inicio, LocalDate fim) {
        if (inicio != null || fim != null) validarDatas(inicio, fim);
        return veiculos.findAll().stream()
                .filter(v -> categoriaId == null || v.getCategoria().getId().equals(categoriaId))
                .filter(v -> ativo == null || v.getAtivo().equals(ativo))
                .filter(v -> inicio == null || disponivel(v, inicio, fim))
                .map(this::response)
                .toList();
    }

    @Transactional
    public VeiculoResponseDto criar(VeiculoRequestDto r) {
        return salvar(new Veiculo(), r);
    }

    @Transactional
    public VeiculoResponseDto atualizar(Long id, VeiculoRequestDto r) {
        return salvar(bloquear(id), r);
    }

    private VeiculoResponseDto salvar(Veiculo v, VeiculoRequestDto r) {
        v.setCategoria(
                categorias.findById(r.categoriaId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria não encontrada")));
        v.setMarca(r.marca());
        v.setModelo(r.modelo());
        v.setAno(r.ano());
        v.setPlaca(r.placa());
        v.setDescricao(r.descricao());
        v.setValorDiaria(r.valorDiaria());
        v.setImagemUrl(r.imagemUrl());
        return response(veiculos.saveAndFlush(v));
    }

    @Transactional
    public VeiculoResponseDto ativar(Long id, boolean ativo) {
        Veiculo v = bloquear(id);
        v.setAtivo(ativo);
        return response(v);
    }
}
