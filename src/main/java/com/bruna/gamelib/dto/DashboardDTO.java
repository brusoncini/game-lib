package com.bruna.gamelib.dto;

import com.bruna.gamelib.enums.StatusJogo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record DashboardDTO(
        long totalJogos,
        Map<StatusJogo, Long> jogosPorStatus,
        long semStatus,
        long totalFavoritos,
        long totalAvaliados,
        @Schema(description = "Média das notas pessoais, nula quando não há avaliações", nullable = true)
        BigDecimal mediaAvaliacoes,
        BigDecimal totalHorasJogadas,
        @Schema(description = "Percentual de jogos com status ZERADO sobre toda a biblioteca")
        BigDecimal percentualZerados,
        List<ItemRanking> rankingGeneros,
        List<ItemRanking> rankingPlataformas) {

    public record ItemRanking(String nome, long quantidade) {}
}
