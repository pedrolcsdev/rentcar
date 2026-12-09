package com.pedrolcs.rentcar.modules.categoria;

import com.pedrolcs.rentcar.modules.categoria.dto.CategoriaRequestDto;
import com.pedrolcs.rentcar.modules.categoria.model.Categoria;
import com.pedrolcs.rentcar.modules.categoria.repository.CategoriaRepository;
import com.pedrolcs.rentcar.modules.categoria.service.CategoriaService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CategoriaServiceTest {
    private final CategoriaRepository repository = mock(CategoriaRepository.class);
    private final CategoriaService service = new CategoriaService(repository);

    @Test
    void criaCategoriaERecusaIdInexistente() {
        when(repository.saveAndFlush(any(Categoria.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var categoria = service.criar(new CategoriaRequestDto("SUV", "Utilitário"));
        assertEquals("SUV", categoria.nome());
        assertEquals("Utilitário", categoria.descricao());
        when(repository.findById(1L)).thenReturn(Optional.empty());
        var erro = assertThrows(ResponseStatusException.class, () -> service.buscar(1L));
        assertEquals(404, erro.getStatusCode().value());
    }
}
