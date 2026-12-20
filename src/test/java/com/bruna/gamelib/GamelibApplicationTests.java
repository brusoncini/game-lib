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
@org.springframework.security.test.context.support.WithMockUser(username = "10001")
@org.springframework.test.context.jdbc.Sql(statements = "insert into usuario(id,email,senha_hash) values(10001,'teste@example.org','teste')")
@Transactional
class GamelibApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired JogoRepository jogos;

    private Jogo salvar(String nome, String genero, String plataforma, boolean favorito, StatusJogo status) {
        Jogo jogo = new Jogo(null, null, nome, genero, plataforma, favorito, status, null, null);
        jogo.setUsuarioId(10001L);
        return jogos.save(jogo);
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

    @Test
    void atualizaHorasSemPerderCapaOuDatas() throws Exception {
        mvc.perform(post("/api/jogos").contentType("application/json").content("""
                {"nome":"Nova","dataInicio":"2024-01-02","capaUrl":"https://example.org/capa.jpg"}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("JOGANDO"))
                .andExpect(jsonPath("$.horasJogadas").value(0));
        Long id = jogos.findAll().getFirst().getId();
        mvc.perform(patch("/api/jogos/{id}/progresso", id).contentType("application/json").content("""
                {"horasJogadas":12.75,"dataConclusao":"2024-01-05"}
                """))
                .andExpect(status().isOk());
        jogos.flush();
        mvc.perform(get("/api/jogos/{id}", id))
                .andExpect(jsonPath("$.status").value("ZERADO"))
                .andExpect(jsonPath("$.horasJogadas").value(12.75))
                .andExpect(jsonPath("$.dataInicio").value("2024-01-02"))
                .andExpect(jsonPath("$.dataConclusao").value("2024-01-05"))
                .andExpect(jsonPath("$.capaUrl").value("https://example.org/capa.jpg"))
                .andExpect(jsonPath("$.ordemDatasValida").doesNotExist());
    }

    @Test
    void comparaConclusaoComInicioSalvo() throws Exception {
        Jogo jogo = salvar("Nova", null, null, false, StatusJogo.JOGANDO);
        jogo.setDataInicio(java.time.LocalDate.of(2024, 3, 10));
        jogos.flush();
        mvc.perform(patch("/api/jogos/{id}/progresso", jogo.getId()).contentType("application/json")
                        .content("{\"dataConclusao\":\"2024-03-09\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"nome\":\" \"}",
            "{\"nome\":\"Nova\",\"horasJogadas\":-1}",
            "{\"nome\":\"Nova\",\"horasJogadas\":0.001}",
            "{\"nome\":\"Nova\",\"dataInicio\":\"2999-01-01\"}",
            "{\"nome\":\"Nova\",\"dataInicio\":\"inválida\"}",
            "{\"nome\":\"Nova\",\"dataInicio\":\"2024-05-20\",\"dataConclusao\":\"2024-05-19\"}",
            "{\"nome\":\"Nova\",\"capaUrl\":\"arquivo\"}",
            "{\"nome\":\"Nova\",\"notaPessoal\":11}"
    })
    void rejeitaCadastroInvalido(String corpo) throws Exception {
        mvc.perform(post("/api/jogos").contentType("application/json").content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rejeitaNotaInvalida() throws Exception {
        mvc.perform(patch("/api/jogos/1/avaliacao").contentType("application/json")
                        .content("{\"notaPessoal\":-1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void somaSessaoAoTotal() throws Exception {
        Long id = salvar("Nova", null, null, false, StatusJogo.QUERO_JOGAR).getId();
        String url = "/api/jogos/{id}/progresso";
        mvc.perform(patch(url, id).contentType("application/json").content("{\"horasJogadas\":87.5}"))
                .andExpect(status().isOk());
        mvc.perform(patch(url, id).contentType("application/json").content("{\"horasAdicionais\":1.25}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("JOGANDO"))
                .andExpect(jsonPath("$.dataInicio").isNotEmpty())
                .andExpect(jsonPath("$.horasJogadas").value(88.75));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"horasAdicionais\":-1}", "{\"horasAdicionais\":2,\"horasJogadas\":1}"})
    void rejeitaIncrementoInvalido(String corpo) throws Exception {
        mvc.perform(patch("/api/jogos/2/progresso").contentType("application/json").content(corpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void statusPreencheDatasSemSobrescreverHistorico() throws Exception {
        Jogo jogo = salvar("Nova", null, null, false, StatusJogo.QUERO_JOGAR);
        String url = "/api/jogos/{id}/status";
        String hoje = java.time.LocalDate.now().toString();
        mvc.perform(patch(url, jogo.getId()).param("status", "JOGANDO"))
                .andExpect(jsonPath("$.dataInicio").value(hoje));
        jogo.setDataInicio(java.time.LocalDate.of(2024, 1, 1));
        mvc.perform(patch(url, jogo.getId()).param("status", "ZERADO"))
                .andExpect(jsonPath("$.dataInicio").value("2024-01-01"))
                .andExpect(jsonPath("$.dataConclusao").value(hoje));
    }

    @Test
    void vinculoExigeChaveEJogoLocal() throws Exception {
        Jogo jogo = salvar("Nova", null, null, false, StatusJogo.JOGANDO);
        mvc.perform(patch("/api/jogos/{id}/rawg/42", jogo.getId())).andExpect(status().isServiceUnavailable());
        mvc.perform(patch("/api/jogos/-1/rawg/42")).andExpect(status().isNotFound());
        jogo.setRawgId(42);
        mvc.perform(patch("/api/jogos/{id}/rawg/42", jogo.getId())).andExpect(status().isConflict());
    }

    @Test
    void dashboardVazioDistingueAusenciaDeNotasDeNotaZero() throws Exception {
        mvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalJogos").value(0))
                .andExpect(jsonPath("$.jogosPorStatus.ZERADO").value(0))
                .andExpect(jsonPath("$.mediaAvaliacoes").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.percentualZerados").value(0))
                .andExpect(jsonPath("$.totalHorasJogadas").value(0))
                .andExpect(jsonPath("$.rankingGeneros").isEmpty())
                .andExpect(jsonPath("$.rankingPlataformas").isEmpty());
    }

    @Test
    void dashboardAgregaGruposSemDuplicarJogosOuIgnorarNotaZero() throws Exception {
        Jogo primeiro = salvar("A", "RPG, Ação, RPG", "PC, Switch", true, StatusJogo.ZERADO);
        primeiro.setNotaPessoal(0);
        primeiro.setHorasJogadas(new java.math.BigDecimal("12.75"));
        Jogo segundo = salvar("B", "RPG, Ação, RPG", "PC, Switch", false, StatusJogo.ZERADO);
        segundo.setNotaPessoal(9);
        segundo.setHorasJogadas(new java.math.BigDecimal("0.50"));
        salvar("C", " rpg , Puzzle", "pc, PC, ", true, null);

        mvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalJogos").value(3))
                .andExpect(jsonPath("$.semStatus").value(1))
                .andExpect(jsonPath("$.jogosPorStatus.ZERADO").value(2))
                .andExpect(jsonPath("$.jogosPorStatus.JOGANDO").value(0))
                .andExpect(jsonPath("$.totalFavoritos").value(2))
                .andExpect(jsonPath("$.totalAvaliados").value(2))
                .andExpect(jsonPath("$.mediaAvaliacoes").value(4.5))
                .andExpect(jsonPath("$.totalHorasJogadas").value(13.25))
                .andExpect(jsonPath("$.percentualZerados").value(66.67))
                .andExpect(jsonPath("$.rankingGeneros.length()").value(3))
                .andExpect(jsonPath("$.rankingGeneros[0].quantidade").value(3))
                .andExpect(jsonPath("$.rankingGeneros[1].nome").value("Ação"))
                .andExpect(jsonPath("$.rankingPlataformas.length()").value(2))
                .andExpect(jsonPath("$.rankingPlataformas[0].quantidade").value(3))
                .andExpect(jsonPath("$.rankingPlataformas[1].quantidade").value(2));
    }

    @Test
    void dashboardDesempataPorNomeEIgnoraCamposVazios() throws Exception {
        salvar("A", "RPG, Aventura", null, false, StatusJogo.JOGADO);
        salvar("B", null, " ", false, StatusJogo.ABANDONADO);
        mvc.perform(get("/api/dashboard"))
                .andExpect(jsonPath("$.rankingGeneros[0].nome").value("Aventura"))
                .andExpect(jsonPath("$.rankingGeneros[1].nome").value("RPG"))
                .andExpect(jsonPath("$.rankingPlataformas").isEmpty())
                .andExpect(jsonPath("$.percentualZerados").value(0));
    }
}
