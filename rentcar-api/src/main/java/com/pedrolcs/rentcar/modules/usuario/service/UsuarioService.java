package com.pedrolcs.rentcar.modules.usuario.service;

import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioRequestDto;
import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioResponseDto;
import com.pedrolcs.rentcar.modules.usuario.enums.PerfilUsuario;
import com.pedrolcs.rentcar.modules.usuario.model.Usuario;
import com.pedrolcs.rentcar.modules.usuario.repository.UsuarioRepository;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final JdbcTemplate jdbc;
    private final Validator validator;
    private final AutenticacaoService autenticacao;

    @Transactional(readOnly = true)
    public List<UsuarioResponseDto> listar() {
        return usuarios.findAll().stream().map(UsuarioResponseDto::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDto buscar(Long id) {
        return UsuarioResponseDto.de(entidade(id));
    }

    @Transactional
    public UsuarioResponseDto alterarPerfil(Long autorId, Long id, PerfilUsuario perfil) {
        bloquearAdministracao();
        if (entidade(autorId).getPerfil() != PerfilUsuario.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Operação não permitida");
        }
        Usuario usuario = entidade(id);
        if (usuario.getPerfil() == PerfilUsuario.ADMIN && perfil == PerfilUsuario.CLIENTE
                && usuarios.countByPerfil(PerfilUsuario.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O último administrador deve manter o perfil");
        }
        usuario.setPerfil(perfil);
        return UsuarioResponseDto.de(usuario);
    }

    @Transactional
    public void criarPrimeiroAdmin(UsuarioRequestDto admin) {
        bloquearAdministracao();
        if (usuarios.countByPerfil(PerfilUsuario.ADMIN) > 0) {
            return;
        }
        if (!validator.validate(admin).isEmpty() || admin.senha().length() < 16) {
            throw new IllegalStateException("Configure os quatro campos RENTCAR_ADMIN_* e uma senha de pelo menos 16 caracteres");
        }
        autenticacao.salvarNovo(admin, PerfilUsuario.ADMIN);
    }

    private void bloquearAdministracao() {
        jdbc.queryForList("SELECT pg_advisory_xact_lock(214140, 1)");
    }

    private Usuario entidade(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
    }
}
