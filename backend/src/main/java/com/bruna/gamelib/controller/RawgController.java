package com.bruna.gamelib.controller;

import com.bruna.gamelib.dto.JogoRawgDTO;
import com.bruna.gamelib.service.RawgService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.io.IOException;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@Tag(name = "RAWG", description = "Consultas ao catálogo externo sem salvar jogos")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/rawg")
public class RawgController {

    private final RawgService rawgService;

    public RawgController(RawgService rawgService) {
        this.rawgService = rawgService;
    }

    @Operation(summary = "Pesquisar jogos por nome na RAWG")
    @GetMapping("/jogos")
    public List<JogoRawgDTO> buscarJogosPorNome(@RequestParam String nome) throws Exception {
        return rawgService.buscarJogosPorNome(nome);
    }

    @Operation(summary = "Consultar jogo pelo ID da RAWG")
    @GetMapping("/jogos/{rawgId}")
    public JogoRawgDTO buscarJogoPorId(@PathVariable Integer rawgId) throws IOException, InterruptedException {
        return rawgService.buscarJogoPorId(rawgId);
    }
}
