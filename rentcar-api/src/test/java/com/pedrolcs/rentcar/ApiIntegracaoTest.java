package com.pedrolcs.rentcar;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.pedrolcs.rentcar.modules.usuario.dto.UsuarioRequestDto;
import com.pedrolcs.rentcar.modules.usuario.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiIntegracaoTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired UsuarioService usuarios;
    @Autowired ObjectMapper json;

    private static final byte[] CHAVE = new SecureRandom().generateSeed(32);

    @DynamicPropertySource
    static void seguranca(DynamicPropertyRegistry registry) {
        registry.add("rentcar.jwt.secret", () -> Base64.getEncoder().encodeToString(CHAVE));
        registry.add("springdoc.swagger-ui.enabled", () -> "false");
        registry.add("springdoc.api-docs.enabled", () -> "false");
    }
    private final HttpClient client = HttpClient.newHttpClient();
    private final String tag = "teste_" + UUID.randomUUID().toString().replace("-", "");

    record Resultado(int status, String corpo) {}

    Resultado requisicao(String metodo, String caminho, String corpo) throws Exception {
        return requisicao(metodo, caminho, corpo, null);
    }

    Resultado requisicao(String metodo, String caminho, String corpo, String token) throws Exception {
        var req = request(caminho, token).method(metodo, corpo == null
                ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(corpo)).build();
        var response = client.send(req, HttpResponse.BodyHandlers.ofString());
        return new Resultado(response.statusCode(), response.body());
    }

    HttpRequest.Builder request(String caminho, String token) {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + caminho))
                .header("Content-Type", "application/json");
        return token == null ? builder : builder.header("Authorization", "Bearer " + token);
    }

    String login(String email, String senha) throws Exception {
        var resultado = requisicao("POST", "/usuarios/login", json.createObjectNode()
                .put("email", email).put("senha", senha).toString());
        assertEquals(200, resultado.status(), resultado.corpo());
        var resposta = json.readTree(resultado.corpo());
        assertFalse(resposta.path("token").asText().isBlank());
        assertFalse(resposta.path("expiraEm").asText().isBlank());
        assertFalse(resposta.path("usuario").has("senha"));
        return resposta.path("token").asText();
    }

    long id(Resultado resultado, int status) {
        assertEquals(status, resultado.status(), resultado.corpo());
        var matcher = Pattern.compile("\\\"id\\\"\\s*:\\s*(\\d+)").matcher(resultado.corpo());
        assertTrue(matcher.find(), resultado.corpo());
        return Long.parseLong(matcher.group(1));
    }

    void status(int esperado, String metodo, String caminho, String corpo) throws Exception {
        status(esperado, metodo, caminho, corpo, null);
    }

    void status(int esperado, String metodo, String caminho, String corpo, String token) throws Exception {
        var resultado = requisicao(metodo, caminho, corpo, token);
        assertEquals(esperado, resultado.status(), metodo + " " + caminho + " " + resultado.corpo());
    }

    @Test
    void rejeitaTokensInvalidosExpiradosESemExpiracao() throws Exception {
        String email = tag + "@exemplo.com";
        try {
            String cadastro = json.createObjectNode().put("nome", "Teste").put("email", email)
                    .put("telefone", "11999999999").put("senha", "senha-teste").put("perfil", "ADMIN").toString();
            var conta = requisicao("POST", "/usuarios", cadastro);
            long id = id(conta, 201);
            assertEquals("CLIENTE", json.readTree(conta.corpo()).path("perfil").asText());
            String senhaLonga = "á".repeat(37);
            status(400, "POST", "/usuarios", cadastro.replace(email, "novo-" + email).replace("senha-teste", senhaLonga));
            status(401, "POST", "/usuarios/login", json.createObjectNode().put("email", email)
                    .put("senha", senhaLonga).toString());
            status(401, "POST", "/usuarios/login", json.createObjectNode().put("email", "fora-" + email)
                    .put("senha", "senha-teste").toString());
            status(401, "GET", "/usuarios/me", null);
            status(401, "GET", "/usuarios/me", null, "invalido");
            status(200, "GET", "/usuarios/me", null, login(email, "senha-teste"));
            var algoritmo = Algorithm.HMAC256(CHAVE);
            var claims = JWT.create().withIssuer("rentcar-api").withSubject(Long.toString(id));
            status(401, "GET", "/usuarios/me", null, claims.sign(algoritmo));
            status(401, "GET", "/usuarios/me", null, claims.withExpiresAt(Instant.now().minusSeconds(1)).sign(algoritmo));
            var outraChave = Algorithm.HMAC256(new SecureRandom().generateSeed(32));
            status(401, "GET", "/usuarios/me", null, claims.withExpiresAt(Instant.now().plusSeconds(60)).sign(outraChave));
            status(401, "GET", "/v3/api-docs", null);
        } finally {
            jdbc.update("DELETE FROM usuario WHERE email = ?", email);
        }
    }

    @Test
    void criaPrimeiroAdministradorSemPromoverContaExistente() throws Exception {
        String emailCliente = tag + "_cliente@exemplo.com";
        String emailAdmin = tag + "_bootstrap@exemplo.com";
        var admin = new UsuarioRequestDto("Admin inicial", emailAdmin, "11999999999", "senha-admin-de-teste");
        try {
            var cadastro = json.createObjectNode().put("nome", "Cliente").put("email", emailCliente)
                    .put("telefone", "11999999999").put("senha", "senha-cliente");
            var pedido = request("/usuarios", null).POST(HttpRequest.BodyPublishers.ofString(cadastro.toString())).build();
            var primeiro = client.sendAsync(pedido, HttpResponse.BodyHandlers.discarding());
            var segundo = client.sendAsync(pedido, HttpResponse.BodyHandlers.discarding());
            assertEquals(List.of(201, 409), List.of(primeiro.join().statusCode(), segundo.join().statusCode())
                    .stream().sorted().toList());
            var colisao = new UsuarioRequestDto(admin.nome(), emailCliente.toUpperCase(), admin.telefone(), admin.senha());
            assertEquals(409, assertThrows(ResponseStatusException.class, () -> usuarios.criarPrimeiroAdmin(colisao))
                    .getStatusCode().value());
            status(403, "GET", "/usuarios", null, login(emailCliente, "senha-cliente"));

            usuarios.criarPrimeiroAdmin(admin);
            String adminToken = login(emailAdmin, admin.senha());
            long adminId = id(requisicao("GET", "/usuarios/me", null, adminToken), 200);
            status(200, "GET", "/usuarios", null, adminToken);
            status(409, "PATCH", "/usuarios/" + adminId + "/perfil", "{\"perfil\":\"CLIENTE\"}", adminToken);
            usuarios.criarPrimeiroAdmin(admin);
            assertEquals(adminId, id(requisicao("GET", "/usuarios/me", null, login(emailAdmin, admin.senha())), 200));
        } finally {
            jdbc.update("DELETE FROM usuario WHERE email IN (?, ?)", emailCliente, emailAdmin);
        }
    }

    @Test
    void exercitaEndpointsEConcorrencia() throws Exception {
        try {
            var usuarioJson = "{\"nome\":\"Teste\",\"email\":\"" + tag + "@exemplo.com\",\"telefone\":\"11999999999\",\"senha\":\"senha-teste\"}";
            var usuario = requisicao("POST", "/usuarios", usuarioJson);
            long usuarioId = id(usuario, 201);
            assertTrue(usuario.corpo().contains("CLIENTE"));
            assertFalse(usuario.corpo().contains("senha"));
            String hash = jdbc.queryForObject("SELECT senha FROM usuario WHERE id = ?", String.class, usuarioId);
            assertNotEquals("senha-teste", hash);
            assertTrue(passwordEncoder.matches("senha-teste", hash));
            status(400, "POST", "/usuarios", usuarioJson.replace("11999999999", "123456"));
            status(409, "POST", "/usuarios", usuarioJson.replace(tag + "@exemplo.com", (tag + "@exemplo.com").toUpperCase()));
            String cliente = login((tag + "@exemplo.com").toUpperCase(), "senha-teste");
            long outroUsuarioId = id(requisicao("POST", "/usuarios", usuarioJson.replace(tag + "@", tag + "_outro@")), 201);
            String outro = login(tag + "_outro@exemplo.com", "senha-teste");
            long adminId = id(requisicao("POST", "/usuarios", usuarioJson.replace(tag + "@", tag + "_admin@")), 201);
            jdbc.update("UPDATE usuario SET perfil = 'ADMIN' WHERE id = ?", adminId);
            String admin = login(tag + "_admin@exemplo.com", "senha-teste");

            status(401, "GET", "/usuarios", null);
            status(401, "GET", "/usuarios/me", null, "invalido");
            status(403, "GET", "/usuarios", null, cliente);
            status(403, "GET", "/usuarios/" + usuarioId, null, cliente);
            status(403, "PATCH", "/usuarios/" + usuarioId + "/perfil", "{\"perfil\":\"ADMIN\"}", cliente);
            assertEquals(usuarioId, id(requisicao("GET", "/usuarios/me", null, cliente), 200));
            var promovido = requisicao("PATCH", "/usuarios/" + outroUsuarioId + "/perfil", "{\"perfil\":\"ADMIN\"}", admin);
            assertEquals(200, promovido.status());
            assertTrue(promovido.corpo().contains("ADMIN"));
            assertTrue(requisicao("GET", "/usuarios/" + outroUsuarioId, null, admin).corpo().contains("ADMIN"));
            status(200, "GET", "/usuarios", null, outro);
            status(400, "PATCH", "/usuarios/" + outroUsuarioId + "/perfil", "{}", admin);
            status(400, "PATCH", "/usuarios/" + outroUsuarioId + "/perfil", "{\"perfil\":\"INVALIDO\"}", admin);
            status(404, "PATCH", "/usuarios/999999999/perfil", "{\"perfil\":\"ADMIN\"}", admin);
            status(200, "PATCH", "/usuarios/" + outroUsuarioId + "/perfil", "{\"perfil\":\"CLIENTE\"}", admin);
            status(403, "GET", "/usuarios", null, outro);
            status(409, "POST", "/usuarios", usuarioJson);
            status(400, "POST", "/usuarios", "{}");
            status(200, "GET", "/usuarios", null, admin);
            status(200, "GET", "/usuarios/" + usuarioId, null, admin);
            status(404, "GET", "/usuarios/999999999", null, admin);

            status(403, "POST", "/categorias", "{}", cliente);
            status(403, "GET", "/veiculos", null, cliente);
            status(401, "GET", "/reservas", null);
            String categoriaJson = "{\"nome\":\"" + tag + "\",\"descricao\":\"Teste\"}";
            long categoriaId = id(requisicao("POST", "/categorias", categoriaJson, admin), 201);
            status(409, "POST", "/categorias", categoriaJson, admin);
            status(200, "GET", "/categorias", null);
            status(200, "GET", "/categorias/" + categoriaId, null, admin);
            status(200, "PUT", "/categorias/" + categoriaId, categoriaJson, admin);
            long descartavelId = id(requisicao("POST", "/categorias", "{\"nome\":\"" + tag + "_excluir\"}", admin), 201);
            status(204, "DELETE", "/categorias/" + descartavelId, null, admin);
            status(404, "GET", "/categorias/" + descartavelId, null, admin);

            String placa = tag;
            String veiculoJson = "{\"marca\":\"Teste\",\"modelo\":\"Teste\",\"ano\":\"2024\",\"placa\":\"" + placa + "\",\"valorDiaria\":100.00,\"categoriaId\":" + categoriaId + "}";
            var veiculo = requisicao("POST", "/veiculos", veiculoJson, admin);
            long veiculoId = id(veiculo, 201);
            assertTrue(veiculo.corpo().contains("\"ano\":\"2024\""));
            status(400, "POST", "/veiculos", veiculoJson.replace("2024", "0000"), admin);
            status(409, "POST", "/veiculos", veiculoJson, admin);
            status(400, "POST", "/veiculos", veiculoJson.replace("100.00", "0"), admin);
            status(200, "GET", "/veiculos", null, admin);
            assertTrue(requisicao("GET", "/veiculos/catalogo?categoriaId=" + categoriaId, null).corpo().contains(placa));
            status(200, "GET", "/veiculos/" + veiculoId, null, admin);
            status(200, "PUT", "/veiculos/" + veiculoId, veiculoJson, admin);
            status(409, "DELETE", "/categorias/" + categoriaId, null, admin);

            var inicio = LocalDate.now().plusDays(10);
            var fim = inicio.plusDays(5);
            String periodo = "dataInicio=" + inicio + "&dataFim=" + fim;
            String reservaJson = "{\"usuarioId\":" + outroUsuarioId + ",\"veiculoId\":" + veiculoId + ",\"dataInicio\":\"" + inicio + "\",\"dataFim\":\"" + fim + "\"}";
            assertEquals("true", requisicao("GET", "/veiculos/" + veiculoId + "/disponibilidade?" + periodo, null).corpo());
            status(400, "POST", "/reservas", reservaJson.replace(fim.toString(), inicio.toString()), cliente);
            status(200, "PATCH", "/veiculos/" + veiculoId + "/desativar", null, admin);
            status(409, "POST", "/reservas", reservaJson, cliente);
            assertFalse(requisicao("GET", "/veiculos/catalogo?categoriaId=" + categoriaId, null).corpo().contains(placa));
            status(200, "PATCH", "/veiculos/" + veiculoId + "/ativar", null, admin);

            var request = request("/reservas", cliente).POST(HttpRequest.BodyPublishers.ofString(reservaJson)).build();
            var primeira = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            var segunda = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            CompletableFuture.allOf(primeira, segunda).join();
            var a = primeira.join(); var b = segunda.join();
            assertTrue((a.statusCode() == 201 && b.statusCode() == 409) || (a.statusCode() == 409 && b.statusCode() == 201), a.statusCode() + " / " + b.statusCode());
            var sucesso = a.statusCode() == 201 ? a : b;
            long reservaId = id(new Resultado(sucesso.statusCode(), sucesso.body()), 201);
            assertTrue(sucesso.body().contains("500.00"), sucesso.body());
            assertTrue(sucesso.body().contains("veiculoMarca"));
            assertTrue(sucesso.body().contains("usuarioNome"));
            assertTrue(requisicao("GET", "/veiculos/" + veiculoId + "/periodos-ocupados?" + periodo, null).corpo().contains(inicio.toString()));
            assertFalse(requisicao("GET", "/veiculos/catalogo?categoriaId=" + categoriaId + "&" + periodo, null).corpo().contains(placa));
            assertEquals("false", requisicao("GET", "/veiculos/" + veiculoId + "/disponibilidade?" + periodo, null).corpo());
            status(401, "GET", "/reservas/minhas", null);
            status(403, "GET", "/reservas", null, cliente);
            status(200, "GET", "/reservas", null, admin);
            status(403, "POST", "/reservas", reservaJson, admin);
            assertEquals(usuarioId, json.readTree(sucesso.body()).path("usuarioId").asLong());
            status(200, "GET", "/reservas/" + reservaId, null, cliente);
            status(404, "GET", "/reservas/" + reservaId, null, outro);
            status(200, "GET", "/reservas/" + reservaId, null, admin);
            status(200, "GET", "/reservas/usuario/" + usuarioId, null, cliente);
            status(403, "GET", "/reservas/usuario/" + usuarioId, null, outro);
            status(200, "GET", "/reservas/usuario/" + usuarioId, null, admin);
            assertTrue(requisicao("GET", "/reservas/minhas?usuarioId=" + outroUsuarioId, null, cliente)
                    .corpo().contains("\"id\":" + reservaId));
            assertEquals("[]", requisicao("GET", "/reservas/minhas?usuarioId=" + usuarioId, null, outro).corpo());
            status(200, "PUT", "/veiculos/" + veiculoId, veiculoJson.replace("100.00", "200.00"), admin);
            assertTrue(requisicao("GET", "/reservas/" + reservaId, null, cliente).corpo().contains("500.00"));
            status(404, "PATCH", "/reservas/" + reservaId + "/cancelar?usuarioId=" + usuarioId, null, outro);
            String reservaAdjacente = reservaJson.replace(inicio.toString(), fim.toString()).replace(fim.toString() + "\"}", fim.plusDays(1).toString() + "\"}");
            status(201, "POST", "/reservas", reservaAdjacente, cliente);
            status(200, "PATCH", "/reservas/" + reservaId + "/cancelar", null, cliente);
            status(409, "PATCH", "/reservas/" + reservaId + "/cancelar", null, cliente);
            assertEquals("true", requisicao("GET", "/veiculos/" + veiculoId + "/disponibilidade?" + periodo, null).corpo());
            assertEquals("[]", requisicao("GET", "/veiculos/" + veiculoId + "/periodos-ocupados?" + periodo, null).corpo());
            long nova = id(requisicao("POST", "/reservas", reservaJson, cliente), 201);
            status(200, "PATCH", "/reservas/" + nova + "/cancelar", null, admin);
            status(401, "PATCH", "/reservas/" + nova + "/cancelar", null);
        } finally {
            jdbc.update("DELETE FROM reserva WHERE usuario_id IN (SELECT id FROM usuario WHERE email = ?)", tag + "@exemplo.com");
            jdbc.update("DELETE FROM veiculo WHERE placa = ?", tag);
            jdbc.update("DELETE FROM categoria WHERE nome IN (?, ?)", tag, tag + "_excluir");
            jdbc.update("DELETE FROM usuario WHERE email IN (?, ?, ?)", tag + "@exemplo.com", tag + "_outro@exemplo.com", tag + "_admin@exemplo.com");
        }
    }
}
