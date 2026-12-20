package com.bruna.gamelib.repository;

import com.bruna.gamelib.entity.Jogo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface JogoRepository extends JpaRepository<Jogo, Long> {
    Optional<Jogo> findByRawgId(Integer rawgId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Jogo> findForUpdateById(Long id);

    boolean existsByRawgId(Integer rawgId);
}
