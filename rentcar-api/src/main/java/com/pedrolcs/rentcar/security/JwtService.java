package com.pedrolcs.rentcar.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;

@Service
public class JwtService {
    private static final String EMISSOR = "rentcar-api";
    private static final Duration DURACAO = Duration.ofMinutes(30);

    private final Algorithm algoritmo;
    private final JWTVerifier verificador;

    public JwtService(@Value("${rentcar.jwt.secret}") String segredo) {
        byte[] chave;
        try {
            chave = Base64.getDecoder().decode(segredo);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("JWT_SECRET deve conter pelo menos 32 bytes em Base64");
        }
        if (chave.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET deve conter pelo menos 32 bytes em Base64");
        }
        algoritmo = Algorithm.HMAC256(chave);
        verificador = JWT.require(algoritmo).withIssuer(EMISSOR)
                .withClaimPresence("exp").withClaimPresence("sub").build();
    }

    public record Token(String valor, Instant expiraEm) {}

    public Token emitir(Long usuarioId) {
        Instant agora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiraEm = agora.plus(DURACAO);
        String valor = JWT.create().withIssuer(EMISSOR).withSubject(usuarioId.toString())
                .withIssuedAt(agora).withExpiresAt(expiraEm).sign(algoritmo);
        return new Token(valor, expiraEm);
    }

    public Optional<Long> identificar(String token) {
        try {
            var jwt = verificador.verify(token);
            if (jwt.getExpiresAtAsInstant() == null) {
                return Optional.empty();
            }
            return Optional.of(Long.parseLong(jwt.getSubject()));
        } catch (JWTVerificationException | NumberFormatException e) {
            return Optional.empty();
        }
    }
}
