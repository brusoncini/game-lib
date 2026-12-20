package com.bruna.gamelib.repository;

import com.bruna.gamelib.entity.Jogo;
import com.bruna.gamelib.enums.StatusJogo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface JogoRepository extends JpaRepository<Jogo, Long> {
    Optional<Jogo> findByRawgId(Integer rawgId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Jogo> findForUpdateById(Long id);

    boolean existsByRawgId(Integer rawgId);

    interface GrupoDashboard {
        StatusJogo getStatus();
        String getGenero();
        String getPlataforma();
        long getQuantidade();
        long getFavoritos();
        long getAvaliacoes();
        Long getSomaNotas();
        BigDecimal getHoras();
    }

    @Query("""
            select j.status as status, j.genero as genero, j.plataforma as plataforma,
                   count(j) as quantidade,
                   sum(case when j.favorito = true then 1 else 0 end) as favoritos,
                   count(j.notaPessoal) as avaliacoes, sum(j.notaPessoal) as somaNotas,
                   sum(j.horasJogadas) as horas
            from Jogo j
            group by j.status, j.genero, j.plataforma
            order by j.genero, j.plataforma
            """)
    List<GrupoDashboard> agruparParaDashboard();
}
