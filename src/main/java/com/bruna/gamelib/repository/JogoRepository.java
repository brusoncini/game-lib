package com.bruna.gamelib.repository;

import com.bruna.gamelib.entity.Jogo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JogoRepository extends JpaRepository<Jogo, Long> {
    Optional<Jogo> findByRawgId(Integer rawgId);

    boolean existsByRawgId(Integer rawgId);
}
