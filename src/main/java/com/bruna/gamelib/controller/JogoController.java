package com.bruna.gamelib.controller;

import com.bruna.gamelib.dto.AvaliacaoJogoDTO;
import com.bruna.gamelib.dto.ProgressoJogoDTO;
import jakarta.validation.Valid;
import com.bruna.gamelib.dto.RespostaErro;
import com.bruna.gamelib.dto.RespostaPaginaDTO;
import com.bruna.gamelib.entity.Jogo;
import com.bruna.gamelib.enums.StatusJogo;
import com.bruna.gamelib.exception.PaginacaoInvalidaException;
import com.bruna.gamelib.service.JogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.io.IOException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Biblioteca", description = "Jogos salvos e avaliações pessoais")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/jogos")
public class JogoController {

    private final JogoService jogoService;

    public JogoController(JogoService jogoService) {
        this.jogoService = jogoService;
    }

    @Operation(summary = "Listar jogos locais por ID crescente",
            description = "Combina todos os filtros. Busca por trechos sem diferenciar maiúsculas de minúsculas.")
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Parâmetros inválidos", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @GetMapping
    public RespostaPaginaDTO<Jogo> listarJogos(
            @RequestParam(required = false) StatusJogo status,
            @RequestParam(required = false) Boolean favorito,
            @Parameter(example = "zelda") @RequestParam(required = false) String nome,
            @Parameter(example = "RPG") @RequestParam(required = false) String genero,
            @Parameter(example = "Switch") @RequestParam(required = false) String plataforma,
            @Parameter(description = "Página a partir de zero", schema = @Schema(minimum = "0"))
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Jogos por página", schema = @Schema(minimum = "1", maximum = "100"))
            @RequestParam(defaultValue = "10") int size
    ) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new PaginacaoInvalidaException();
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by("id"));
        Page<Jogo> paginaJogos = jogoService.filtrarJogos(status, favorito, nome, genero, plataforma, pageable);

        return new RespostaPaginaDTO<>(
                paginaJogos.getContent(),
                paginaJogos.getNumber(),
                paginaJogos.getSize(),
                paginaJogos.getTotalElements(),
                paginaJogos.getTotalPages()
        );
    }

    @Operation(summary = "Consultar jogo pelo ID local")
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Jogo não encontrado", content = @Content)
    @GetMapping("/{id}")
    public ResponseEntity<Jogo> buscarJogoPorId(@PathVariable Long id) {
        return jogoService.buscarJogoPorId(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Salvar jogo manualmente")
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Dados inválidos", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @PostMapping
    public Jogo salvarJogo(@Valid @RequestBody Jogo jogo) {
        return jogoService.salvarJogo(jogo);
    }

    @Operation(summary = "Atualizar cadastro do jogo")
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Jogo não encontrado", content = @Content)
    @ApiResponse(responseCode = "400", description = "Dados inválidos", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @PutMapping("/{id}")
    public ResponseEntity<Jogo> atualizarJogo(
            @PathVariable Long id,
            @Valid @RequestBody Jogo jogo) {
        return jogoService.atualizarJogo(id, jogo).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Excluir jogo")
    @ApiResponse(responseCode = "204", description = "Jogo excluído", content = @Content)
    @ApiResponse(responseCode = "404", description = "Jogo não encontrado", content = @Content)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletarJogo(@PathVariable Long id) {
        boolean deletou = jogoService.deletarJogo(id);

        if (deletou) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.notFound().build();
    }

    @Operation(summary = "Importar jogo da RAWG")
    @ApiResponse(responseCode = "201", description = "Jogo importado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "Jogo já importado", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @ApiResponse(responseCode = "400", description = "Parâmetros inválidos", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @PostMapping("/importar/{rawgId}")
    public ResponseEntity<Jogo> importarJogoDaRawg(
            @PathVariable Integer rawgId,
            @RequestParam(defaultValue = "QUERO_JOGAR") StatusJogo status,
            @RequestParam(defaultValue = "false") Boolean favorito

    ) throws IOException, InterruptedException {
        Jogo jogoImportado = jogoService.importarJogoDaRawg(rawgId, status, favorito);

        return ResponseEntity.status(201).body(jogoImportado);
    }

    @Operation(summary = "Alterar status")
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Jogo não encontrado", content = @Content)
    @ApiResponse(responseCode = "400", description = "Parâmetros inválidos", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @PatchMapping("/{id}/status")
    public ResponseEntity<Jogo> atualizarStatus(
            @PathVariable Long id,
            @RequestParam StatusJogo status
    ) {
        return jogoService.atualizarStatus(id, status).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Marcar ou desmarcar favorito")
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Jogo não encontrado", content = @Content)
    @ApiResponse(responseCode = "400", description = "Parâmetros inválidos", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @PatchMapping("/{id}/favorito")
    public ResponseEntity<Jogo> atualizarFavorito(
            @PathVariable Long id,
            @RequestParam Boolean favorito
    ) {
        return jogoService.atualizarFavorito(id, favorito).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Atualizar nota de 0 a 10 ou comentário")
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Jogo não encontrado", content = @Content)
    @ApiResponse(responseCode = "400", description = "Nota ou comentário inválido", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @PatchMapping("/{id}/avaliacao")
    public ResponseEntity<Jogo> atualizarAvaliacao(
            @PathVariable Long id,
            @Valid @RequestBody AvaliacaoJogoDTO avaliacao
    ) {
        return jogoService.atualizarAvaliacao(id, avaliacao).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Atualizar progresso", description = "horasJogadas substitui o total e horasAdicionais soma uma sessão. Início marca JOGANDO e conclusão marca ZERADO.")
    @ApiResponse(responseCode = "200", description = "Progresso atualizado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Dados inválidos", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @ApiResponse(responseCode = "404", description = "Jogo não encontrado", content = @Content)
    @PatchMapping("/{id}/progresso")
    public ResponseEntity<Jogo> atualizarProgresso(@PathVariable Long id, @Valid @RequestBody ProgressoJogoDTO progresso) {
        return jogoService.atualizarProgresso(id, progresso)
                .map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Vincular jogo manual à RAWG e buscar capa, gênero e plataformas")
    @ApiResponse(responseCode = "200", description = "Jogo vinculado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Jogo local ou externo não encontrado", content = @Content)
    @ApiResponse(responseCode = "409", description = "Vínculo já existente", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @ApiResponse(responseCode = "503", description = "RAWG não configurada", content = @Content(schema = @Schema(implementation = RespostaErro.class)))
    @PatchMapping("/{id}/rawg/{rawgId}")
    public ResponseEntity<Jogo> vincularRawg(@PathVariable Long id, @PathVariable Integer rawgId)
            throws IOException, InterruptedException {
        return jogoService.vincularRawg(id, rawgId)
                .map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }
}
