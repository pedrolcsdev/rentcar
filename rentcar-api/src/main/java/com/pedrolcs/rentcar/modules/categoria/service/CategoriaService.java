package com.pedrolcs.rentcar.modules.categoria.service;

import com.pedrolcs.rentcar.modules.categoria.dto.CategoriaRequestDto;
import com.pedrolcs.rentcar.modules.categoria.dto.CategoriaResponseDto;
import com.pedrolcs.rentcar.modules.categoria.model.Categoria;
import com.pedrolcs.rentcar.modules.categoria.repository.CategoriaRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoriaService {
    private final CategoriaRepository repository;

    public List<CategoriaResponseDto> listar() {
        return repository.findAll().stream().map(this::response).toList();
    }

    public CategoriaResponseDto buscar(Long id) {
        return response(entidade(id));
    }

    @Transactional
    public CategoriaResponseDto criar(CategoriaRequestDto request) {
        return salvar(new Categoria(), request);
    }

    @Transactional
    public CategoriaResponseDto atualizar(Long id, CategoriaRequestDto request) {
        return salvar(entidade(id), request);
    }

    @Transactional
    public void excluir(Long id) {
        repository.delete(entidade(id));
        repository.flush();
    }

    private CategoriaResponseDto salvar(Categoria categoria, CategoriaRequestDto request) {
        categoria.setNome(request.nome());
        categoria.setDescricao(request.descricao());
        return response(repository.saveAndFlush(categoria));
    }

    private Categoria entidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria não encontrada"));
    }

    private CategoriaResponseDto response(Categoria categoria) {
        return new CategoriaResponseDto(
                categoria.getId(), categoria.getNome(), categoria.getDescricao());
    }
}
