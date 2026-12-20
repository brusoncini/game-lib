package com.bruna.gamelib;

import com.bruna.gamelib.entity.Jogo;
import com.bruna.gamelib.enums.StatusJogo;
import java.util.Optional;
import java.math.BigDecimal;
import com.bruna.gamelib.repository.JogoRepository;
import com.bruna.gamelib.service.JogoService;
import com.bruna.gamelib.service.RawgService;
import com.sun.net.httpserver.HttpServer;
import jakarta.validation.Validator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ImportacaoTests {
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "https://example.org/capa.jpg")
    void importaComOuSemCapa(String capa) throws Exception {
        var servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        String imagem = capa == null ? "null" : "\"" + capa + "\"";
        byte[] resposta = """
                {"id":42,"name":"Nova","background_image":%s}
                """.formatted(imagem).getBytes(StandardCharsets.UTF_8);
        servidor.createContext("/games/42", chamada -> {
            chamada.sendResponseHeaders(200, resposta.length);
            try (var corpo = chamada.getResponseBody()) {
                corpo.write(resposta);
            }
        });
        servidor.start();
        try {
            var rawg = new RawgService();
            ReflectionTestUtils.setField(rawg, "apiKey", "teste");
            ReflectionTestUtils.setField(rawg, "apiUrl", "http://127.0.0.1:" + servidor.getAddress().getPort());
            var jogos = mock(JogoRepository.class);
            when(jogos.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
            var service = new JogoService(jogos, rawg, mock(Validator.class), mock(com.bruna.gamelib.security.UsuarioAtual.class));
            var jogo = service.importarJogoDaRawg(42, StatusJogo.QUERO_JOGAR, false);
            assertEquals(capa, jogo.getCapaUrl());
            assertEquals("Nova", jogo.getNome());
        } finally {
            servidor.stop(0);
        }
    }

    @org.junit.jupiter.api.Test
    void vinculaSemPerderDadosPessoais() throws Exception {
        var local = new Jogo(2L, null, "Nova", null, "PC", true, StatusJogo.ZERADO, 9, "Bom");
        local.setHorasJogadas(new BigDecimal("87.5"));
        var jogos = mock(JogoRepository.class);
        when(jogos.findByIdAndUsuarioId(2L, 0L)).thenReturn(Optional.of(local));
        when(jogos.save(local)).thenReturn(local);
        var rawg = mock(RawgService.class);
        var dados = new com.bruna.gamelib.dto.JogoRawgDTO(42, "Outro nome", null, null, "RPG", "PC, Switch");
        dados.setCapaUrl("https://example.org/capa.jpg");
        when(rawg.buscarJogoPorId(42)).thenReturn(dados);
        var service = new JogoService(jogos, rawg, mock(Validator.class), mock(com.bruna.gamelib.security.UsuarioAtual.class));
        var jogo = service.vincularRawg(2L, 42).orElseThrow();
        assertEquals(42, jogo.getRawgId());
        assertEquals("Nova", jogo.getNome());
        assertEquals("PC", jogo.getPlataforma());
        assertEquals("RPG", jogo.getGenero());
        assertEquals(dados.getCapaUrl(), jogo.getCapaUrl());
        assertEquals(new BigDecimal("87.5"), jogo.getHorasJogadas());
        assertEquals(9, jogo.getNotaPessoal());
    }
}
