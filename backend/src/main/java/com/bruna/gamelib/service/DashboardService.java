package com.bruna.gamelib.service;

import com.bruna.gamelib.dto.DashboardDTO;
import com.bruna.gamelib.dto.DashboardDTO.ItemRanking;
import com.bruna.gamelib.enums.StatusJogo;
import com.bruna.gamelib.repository.JogoRepository;
import com.bruna.gamelib.security.UsuarioAtual;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class DashboardService {
    private final UsuarioAtual usuario;
    private final JogoRepository jogos;

    public DashboardService(JogoRepository jogos, UsuarioAtual usuario) {
        this.usuario = usuario;
        this.jogos = jogos;
    }

    public DashboardDTO consultar() {
        var porStatus = new EnumMap<StatusJogo, Long>(StatusJogo.class);
        for (StatusJogo status : StatusJogo.values()) {
            porStatus.put(status, 0L);
        }
        var generos = new Ranking();
        var plataformas = new Ranking();
        long total = 0, semStatus = 0, favoritos = 0, avaliados = 0, notas = 0;
        BigDecimal horas = BigDecimal.ZERO;

        for (var grupo : jogos.agruparParaDashboard(usuario.id())) {
            long quantidade = grupo.getQuantidade();
            total += quantidade;
            if (grupo.getStatus() == null) {
                semStatus += quantidade;
            } else {
                porStatus.merge(grupo.getStatus(), quantidade, Long::sum);
            }
            favoritos += grupo.getFavoritos();
            avaliados += grupo.getAvaliacoes();
            if (grupo.getSomaNotas() != null) {
                notas += grupo.getSomaNotas();
            }
            horas = horas.add(grupo.getHoras());
            generos.contar(grupo.getGenero(), quantidade);
            plataformas.contar(grupo.getPlataforma(), quantidade);
        }

        BigDecimal media = avaliados == 0 ? null : BigDecimal.valueOf(notas)
                .divide(BigDecimal.valueOf(avaliados), 2, RoundingMode.HALF_UP);
        BigDecimal percentual = total == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(porStatus.get(StatusJogo.ZERADO))
                .movePointRight(2).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
        return new DashboardDTO(total, porStatus, semStatus, favoritos, avaliados, media, horas,
                percentual, generos.ordenar(), plataformas.ordenar());
    }

    private static class Ranking {
        private final Map<String, Long> contagens = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        void contar(String valores, long quantidade) {
            if (valores == null) {
                return;
            }
            // A RAWG guarda vários nomes separados por vírgulas. Cada jogo conta uma vez por nome.
            var unicos = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (String valor : valores.split(",")) {
                String nome = valor.strip();
                if (!nome.isEmpty() && unicos.add(nome)) {
                    contagens.merge(nome, quantidade, Long::sum);
                }
            }
        }

        List<ItemRanking> ordenar() {
            return contagens.entrySet().stream()
                    .map(item -> new ItemRanking(item.getKey(), item.getValue()))
                    .sorted(Comparator.comparingLong(ItemRanking::quantidade).reversed()
                            .thenComparing(ItemRanking::nome, String.CASE_INSENSITIVE_ORDER))
                    .toList();
        }
    }
}
