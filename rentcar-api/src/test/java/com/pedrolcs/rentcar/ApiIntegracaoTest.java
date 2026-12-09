package com.pedrolcs.rentcar;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiIntegracaoTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    private final HttpClient client = HttpClient.newHttpClient();
    private final String tag = "teste_" + UUID.randomUUID().toString().replace("-", "");

    record Resultado(int status, String corpo) {}

    Resultado requisicao(String metodo, String caminho, String corpo) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + caminho));
        var body = corpo == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(corpo);
        var response = client.send(builder.header("Content-Type", "application/json").method(metodo, body).build(), HttpResponse.BodyHandlers.ofString());
        return new Resultado(response.statusCode(), response.body());
    }

    long id(Resultado resultado, int status) {
        assertEquals(status, resultado.status(), resultado.corpo());
        var matcher = Pattern.compile("\\\"id\\\"\\s*:\\s*(\\d+)").matcher(resultado.corpo());
        assertTrue(matcher.find(), resultado.corpo());
        return Long.parseLong(matcher.group(1));
    }

    void status(int esperado, String metodo, String caminho, String corpo) throws Exception {
        var resultado = requisicao(metodo, caminho, corpo);
        assertEquals(esperado, resultado.status(), metodo + " " + caminho + " " + resultado.corpo());
    }

    @Test
    void exercitaEndpointsEConcorrencia() throws Exception {
        try {
            var usuarioJson = "{\"nome\":\"Teste\",\"email\":\"" + tag + "@exemplo.com\",\"telefone\":\"11999999999\",\"senha\":\"senha-teste\"}";
            var usuario = requisicao("POST", "/usuarios", usuarioJson);
            long usuarioId = id(usuario, 201);
            assertTrue(usuario.corpo().contains("CLIENTE"));
            assertFalse(usuario.corpo().contains("senha"));
            assertEquals("senha-teste", jdbc.queryForObject("SELECT senha FROM usuario WHERE id = ?", String.class, usuarioId));
            status(400, "POST", "/usuarios", usuarioJson.replace("11999999999", "123456"));
            status(409, "POST", "/usuarios", usuarioJson.replace(tag + "@exemplo.com", (tag + "@exemplo.com").toUpperCase()));
            status(200, "POST", "/usuarios/login", "{\"email\":\"" + (tag + "@exemplo.com").toUpperCase() + "\",\"senha\":\"senha-teste\"}");
            long outroUsuarioId = id(requisicao("POST", "/usuarios", usuarioJson.replace(tag + "@", tag + "_outro@")), 201);
            var promovido = requisicao("PATCH", "/usuarios/" + outroUsuarioId + "/perfil", "{\"perfil\":\"ADMIN\"}");
            assertEquals(200, promovido.status());
            assertTrue(promovido.corpo().contains("ADMIN"));
            assertTrue(requisicao("GET", "/usuarios/" + outroUsuarioId, null).corpo().contains("ADMIN"));
            status(400, "PATCH", "/usuarios/" + outroUsuarioId + "/perfil", "{}");
            status(400, "PATCH", "/usuarios/" + outroUsuarioId + "/perfil", "{\"perfil\":\"INVALIDO\"}");
            status(404, "PATCH", "/usuarios/999999999/perfil", "{\"perfil\":\"ADMIN\"}");
            status(200, "PATCH", "/usuarios/" + outroUsuarioId + "/perfil", "{\"perfil\":\"CLIENTE\"}");
            status(409, "POST", "/usuarios", usuarioJson);
            status(400, "POST", "/usuarios", "{}");
            status(200, "GET", "/usuarios", null);
            status(200, "GET", "/usuarios/" + usuarioId, null);
            status(404, "GET", "/usuarios/999999999", null);

            String categoriaJson = "{\"nome\":\"" + tag + "\",\"descricao\":\"Teste\"}";
            long categoriaId = id(requisicao("POST", "/categorias", categoriaJson), 201);
            status(409, "POST", "/categorias", categoriaJson);
            status(200, "GET", "/categorias", null);
            status(200, "GET", "/categorias/" + categoriaId, null);
            status(200, "PUT", "/categorias/" + categoriaId, categoriaJson);
            long descartavelId = id(requisicao("POST", "/categorias", "{\"nome\":\"" + tag + "_excluir\"}"), 201);
            status(204, "DELETE", "/categorias/" + descartavelId, null);
            status(404, "GET", "/categorias/" + descartavelId, null);

            String placa = tag;
            String veiculoJson = "{\"marca\":\"Teste\",\"modelo\":\"Teste\",\"ano\":\"2024\",\"placa\":\"" + placa + "\",\"valorDiaria\":100.00,\"categoriaId\":" + categoriaId + "}";
            var veiculo = requisicao("POST", "/veiculos", veiculoJson);
            long veiculoId = id(veiculo, 201);
            assertTrue(veiculo.corpo().contains("\"ano\":\"2024\""));
            status(400, "POST", "/veiculos", veiculoJson.replace("2024", "0000"));
            status(409, "POST", "/veiculos", veiculoJson);
            status(400, "POST", "/veiculos", veiculoJson.replace("100.00", "0"));
            status(200, "GET", "/veiculos", null);
            assertTrue(requisicao("GET", "/veiculos/catalogo?categoriaId=" + categoriaId, null).corpo().contains(placa));
            status(200, "GET", "/veiculos/" + veiculoId, null);
            status(200, "PUT", "/veiculos/" + veiculoId, veiculoJson);
            status(409, "DELETE", "/categorias/" + categoriaId, null);

            var inicio = LocalDate.now().plusDays(10);
            var fim = inicio.plusDays(5);
            String periodo = "dataInicio=" + inicio + "&dataFim=" + fim;
            String reservaJson = "{\"usuarioId\":" + usuarioId + ",\"veiculoId\":" + veiculoId + ",\"dataInicio\":\"" + inicio + "\",\"dataFim\":\"" + fim + "\"}";
            assertEquals("true", requisicao("GET", "/veiculos/" + veiculoId + "/disponibilidade?" + periodo, null).corpo());
            status(400, "POST", "/reservas", reservaJson.replace(fim.toString(), inicio.toString()));
            status(200, "PATCH", "/veiculos/" + veiculoId + "/desativar", null);
            status(409, "POST", "/reservas", reservaJson);
            assertFalse(requisicao("GET", "/veiculos/catalogo?categoriaId=" + categoriaId, null).corpo().contains(placa));
            status(200, "PATCH", "/veiculos/" + veiculoId + "/ativar", null);

            var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/reservas"))
                    .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(reservaJson)).build();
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
            status(200, "GET", "/reservas", null);
            status(200, "GET", "/reservas/" + reservaId, null);
            status(200, "GET", "/reservas/usuario/" + usuarioId, null);
            status(200, "PUT", "/veiculos/" + veiculoId, veiculoJson.replace("100.00", "200.00"));
            assertTrue(requisicao("GET", "/reservas/" + reservaId, null).corpo().contains("500.00"));
            status(403, "PATCH", "/reservas/" + reservaId + "/cancelar?usuarioId=" + outroUsuarioId, null);
            String reservaAdjacente = reservaJson.replace(inicio.toString(), fim.toString()).replace(fim.toString() + "\"}", fim.plusDays(1).toString() + "\"}");
            status(201, "POST", "/reservas", reservaAdjacente);
            status(200, "PATCH", "/reservas/" + reservaId + "/cancelar?usuarioId=" + usuarioId, null);
            status(409, "PATCH", "/reservas/" + reservaId + "/cancelar?usuarioId=" + usuarioId, null);
            assertEquals("true", requisicao("GET", "/veiculos/" + veiculoId + "/disponibilidade?" + periodo, null).corpo());
            assertEquals("[]", requisicao("GET", "/veiculos/" + veiculoId + "/periodos-ocupados?" + periodo, null).corpo());
            status(201, "POST", "/reservas", reservaJson);
        } finally {
            jdbc.update("DELETE FROM reserva WHERE usuario_id IN (SELECT id FROM usuario WHERE email = ?)", tag + "@exemplo.com");
            jdbc.update("DELETE FROM veiculo WHERE placa = ?", tag);
            jdbc.update("DELETE FROM categoria WHERE nome IN (?, ?)", tag, tag + "_excluir");
            jdbc.update("DELETE FROM usuario WHERE email IN (?, ?)", tag + "@exemplo.com", tag + "_outro@exemplo.com");
        }
    }
}
