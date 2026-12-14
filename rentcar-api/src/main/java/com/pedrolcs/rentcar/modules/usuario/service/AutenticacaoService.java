package com.pedrolcs.rentcar.modules.usuario.service;

import com.pedrolcs.rentcar.modules.usuario.dto.LoginRequestDto;
import com.pedrolcs.rentcar.modules.usuario.dto.LoginResponseDto;
import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioRequestDto;
import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioResponseDto;
import com.pedrolcs.rentcar.modules.usuario.enums.PerfilUsuario;
import com.pedrolcs.rentcar.modules.usuario.model.Usuario;
import com.pedrolcs.rentcar.modules.usuario.repository.UsuarioRepository;
import com.pedrolcs.rentcar.security.JwtService;
import com.pedrolcs.rentcar.security.UsuarioLogin;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AutenticacaoService {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwt;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder senhas;

    public LoginResponseDto login(LoginRequestDto request) {
        try {
            if (senhaMuitoLonga(request.senha())) {
                throw new BadCredentialsException("Senha inválida");
            }
            var credenciais = UsernamePasswordAuthenticationToken.unauthenticated(request.email().trim(), request.senha());
            var principal = (UsuarioLogin) authenticationManager.authenticate(credenciais).getPrincipal();
            var token = jwt.emitir(principal.usuario().id());
            return new LoginResponseDto(token.valor(), token.expiraEm(), principal.usuario());
        } catch (BadCredentialsException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
        }
    }

    @Transactional
    public UsuarioResponseDto cadastrar(UsuarioRequestDto request) {
        return salvarNovo(request, PerfilUsuario.CLIENTE);
    }

    UsuarioResponseDto salvarNovo(UsuarioRequestDto request, PerfilUsuario perfil) {
        if (senhaMuitoLonga(request.senha())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A senha deve ter no máximo 72 bytes em UTF-8");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (!usuarios.findByEmailIgnoreCase(email).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado");
        }
        Usuario usuario = new Usuario();
        usuario.setNome(request.nome());
        usuario.setEmail(email);
        usuario.setTelefone(request.telefone());
        usuario.setSenha(senhas.encode(request.senha()));
        usuario.setPerfil(perfil);
        return UsuarioResponseDto.de(usuarios.saveAndFlush(usuario));
    }

    private static boolean senhaMuitoLonga(String senha) {
        return senha.getBytes(StandardCharsets.UTF_8).length > 72;
    }
}
