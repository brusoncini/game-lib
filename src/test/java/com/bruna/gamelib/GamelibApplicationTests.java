package com.bruna.gamelib;

import com.bruna.gamelib.entity.Jogo;
import com.bruna.gamelib.enums.StatusJogo;
import com.bruna.gamelib.repository.JogoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "RAWG_API_KEY=")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GamelibApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired JogoRepository jogos;

    private Jogo salvar(String nome, String genero, String plataforma, boolean favorito, StatusJogo status) {
        return jogos.save(new Jogo(null, null, nome, genero, plataforma, favorito, status, null, null));
    }

    @Test
    void paginaPorIdComTotais() throws Exception {
        salvar("Zeta", null, null, false, null);
        salvar("Alfa", null, null, true, null);
        mvc.perform(get("/api/jogos?page=1&size=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo[0].nome").value("Alfa"))
                .andExpect(jsonPath("$.paginaAtual").value(1))
                .andExpect(jsonPath("$.tamanhoPagina").value(1))
                .andExpect(jsonPath("$.totalElementos").value(2))
                .andExpect(jsonPath("$.totalPaginas").value(2));
    }

    @Test
    void combinaFiltrosAntesDePaginar() throws Exception {
        salvar("Orion", "RPG", "PC", false, StatusJogo.JOGANDO);
        salvar("Nova", "Puzzle", "PC", false, StatusJogo.JOGANDO);
        salvar("Nova", "RPG", "Switch", false, StatusJogo.JOGANDO);
        salvar("Nova", "RPG", "PC", true, StatusJogo.JOGANDO);
        salvar("Nova", "RPG", "PC", false, StatusJogo.ZERADO);
        salvar("Supernova", "Action, RPG", "Switch, PC", false, StatusJogo.JOGANDO);
        mvc.perform(get("/api/jogos?genero=rp&plataforma=pc&favorito=false&status=JOGANDO&size=1")
                        .param("nome", " NOVA "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].nome").value("Supernova"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "page=abc", "page=2147483647"})
    void rejeitaPaginacaoInvalida(String parametro) throws Exception {
        mvc.perform(get("/api/jogos?" + parametro))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/rawg/jogos?nome=teste", "/api/rawg/jogos/1"})
    void consultaSemChaveRetorna503(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void importacaoSemChaveRetorna503() throws Exception {
        mvc.perform(post("/api/jogos/importar/1")).andExpect(status().isServiceUnavailable());
    }

    @Test
    void documentaAsDuasApis() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/jogos'].get.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/rawg/jogos'].get.summary").exists());
    }
}
