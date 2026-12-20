package com.bruna.gamelib;

import com.bruna.gamelib.entity.Jogo;
import com.bruna.gamelib.repository.JogoRepository;
import com.bruna.gamelib.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "RAWG_API_KEY=")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AutenticacaoTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UsuarioRepository usuarios;
    @Autowired BCryptPasswordEncoder senhas;
    @Autowired JogoRepository jogos;

    private static final String AUTH = "Authorization";
    private static final String CADASTRO = "/api/auth/cadastro";
    private static final String LOGIN = "/api/auth/login";
    private static final String JOGOS = "/api/jogos";

    private String credenciais(String nome) {
        return """
                {"email":"%s@example.org","senha":"senha-de-teste"}
                """.formatted(nome);
    }

    private String entrar(String nome) throws Exception {
        mvc.perform(post(CADASTRO).contentType("application/json").content(credenciais(nome)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.senhaHash").doesNotExist());
        String resposta = mvc.perform(post(LOGIN).contentType("application/json").content(credenciais(nome)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.expiraEm").exists())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(resposta).get("token").asText();
    }

    @Test
    void protegeApiEMantemDocumentacaoPublica() throws Exception {
        for (String url : new String[]{JOGOS, "/api/dashboard", "/api/rawg/jogos?nome=Nova"}) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized());
        }
        mvc.perform(get(JOGOS).header(AUTH, "Bearer invalido")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void normalizaEmailProtegeSenhaERejeitaDuplicatas() throws Exception {
        entrar("Ana");
        var conta = usuarios.findByEmail("ana@example.org").orElseThrow();
        assertTrue(senhas.matches("senha-de-teste", conta.getSenhaHash()));
        mvc.perform(post(CADASTRO).contentType("application/json").content(credenciais("ANA")))
                .andExpect(status().isConflict());
        mvc.perform(post(LOGIN).contentType("application/json").content(credenciais("ana").replace("teste", "outra")))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(CADASTRO).contentType("application/json").content(credenciais("bia").replace("senha-de-teste", "curta")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void isolaBibliotecasDashboardEJogosLegados() throws Exception {
        Jogo legado = new Jogo();
        legado.setNome("Antigo");
        jogos.saveAndFlush(legado);
        String ana = entrar("ana");
        String bia = entrar("bia");
        String corpo = """
                {"nome":"Nova","rawgId":42,"usuarioId":999,"id":999}
                """;
        JsonNode jogo = json.readTree(mvc.perform(post(JOGOS).header(AUTH, ana)
                        .contentType("application/json").content(corpo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuarioId").doesNotExist())
                .andReturn().getResponse().getContentAsString());
        String url = JOGOS + "/" + jogo.get("id").asLong();
        mvc.perform(get(url).header(AUTH, ana)).andExpect(status().isOk());
        mvc.perform(get(JOGOS).header(AUTH, bia)).andExpect(jsonPath("$.totalElementos").value(0));
        mvc.perform(get("/api/dashboard").header(AUTH, ana)).andExpect(jsonPath("$.totalJogos").value(1));
        mvc.perform(get("/api/dashboard").header(AUTH, bia)).andExpect(jsonPath("$.totalJogos").value(0));
        mvc.perform(get(url).header(AUTH, bia)).andExpect(status().isNotFound());
        mvc.perform(put(url).header(AUTH, bia).contentType("application/json").content(corpo))
                .andExpect(status().isNotFound());
        mvc.perform(patch(url + "/status?status=ZERADO").header(AUTH, bia)).andExpect(status().isNotFound());
        mvc.perform(patch(url + "/progresso").header(AUTH, bia).contentType("application/json").content("{}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete(url).header(AUTH, bia)).andExpect(status().isNotFound());
        mvc.perform(post(JOGOS).header(AUTH, bia).contentType("application/json").content(corpo))
                .andExpect(status().isOk());
        jogos.flush();
        mvc.perform(get(JOGOS).header(AUTH, ana)).andExpect(jsonPath("$.totalElementos").value(1));
    }
}
