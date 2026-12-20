package com.bruna.gamelib.service;

import com.bruna.gamelib.dto.AvaliacaoJogoDTO;
import com.bruna.gamelib.dto.JogoRawgDTO;
import com.bruna.gamelib.entity.Jogo;
import com.bruna.gamelib.enums.StatusJogo;
import com.bruna.gamelib.exception.JogoJaImportadoException;
import com.bruna.gamelib.dto.ProgressoJogoDTO;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import com.bruna.gamelib.repository.JogoRepository;
import com.bruna.gamelib.security.UsuarioAtual;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Optional;

@Service
public class JogoService {

    private final UsuarioAtual usuario;
    private final JogoRepository jogoRepository;
    private final RawgService rawgService;

    private final Validator validator;

    public JogoService(JogoRepository jogoRepository, RawgService rawgService, Validator validator, UsuarioAtual usuario) {
        this.usuario = usuario;
        this.validator = validator;
        this.jogoRepository = jogoRepository;
        this.rawgService = rawgService;
    }

    public Optional<Jogo> buscarJogoPorId(Long id) {
        return jogoRepository.findByIdAndUsuarioId(id, usuario.id());
    }

    private void aplicarStatus(Jogo jogo, StatusJogo status) {
        jogo.setStatus(status);
        if (status == StatusJogo.JOGANDO && jogo.getDataInicio() == null) {
            // Uma conclusão histórica impede inferir um início posterior a ela.
            if (jogo.getDataConclusao() == null) {
                jogo.setDataInicio(LocalDate.now());
            }
        } else if (status == StatusJogo.ZERADO && jogo.getDataConclusao() == null) {
            jogo.setDataConclusao(LocalDate.now());
        }
    }

    private void sincronizarHoras(Jogo jogo) {
        if (jogo.getHorasJogadas() != null && jogo.getHorasJogadas().signum() > 0
                && jogo.getDataConclusao() == null) {
            aplicarStatus(jogo, StatusJogo.JOGANDO);
        }
    }

    private void sincronizarCadastro(Jogo jogo) {
        if (jogo.getDataConclusao() != null) {
            jogo.setStatus(StatusJogo.ZERADO);
        } else if (jogo.getDataInicio() != null && jogo.getStatus() != StatusJogo.ZERADO) {
            jogo.setStatus(StatusJogo.JOGANDO);
        } else {
            aplicarStatus(jogo, jogo.getStatus());
        }
    }

    public Jogo salvarJogo(Jogo jogo) {
        jogo.setId(null);
        jogo.setUsuarioId(usuario.id());
        sincronizarCadastro(jogo);
        sincronizarHoras(jogo);
        return jogoRepository.save(jogo);
    }

    @Transactional
    public Optional<Jogo> atualizarJogo(Long id, Jogo jogoAtualizado) {
        return jogoRepository.findByIdAndUsuarioId(id, usuario.id()).map(jogo -> {
            jogo.setNome(jogoAtualizado.getNome());
            jogo.setGenero(jogoAtualizado.getGenero());
            jogo.setPlataforma(jogoAtualizado.getPlataforma());
            if (jogoAtualizado.getStatus() != null) {
                jogo.setStatus(jogoAtualizado.getStatus());
            }
            jogo.setFavorito(jogoAtualizado.getFavorito());
            if (jogoAtualizado.getNotaPessoal() != null) {
                jogo.setNotaPessoal(jogoAtualizado.getNotaPessoal());
            }
            if (jogoAtualizado.getComentario() != null) {
                jogo.setComentario(jogoAtualizado.getComentario());
            }
            if (jogoAtualizado.getRawgId() != null) {
                jogo.setRawgId(jogoAtualizado.getRawgId());
            }
            if (jogoAtualizado.getCapaUrl() != null) {
                jogo.setCapaUrl(jogoAtualizado.getCapaUrl());
            }
            if (jogoAtualizado.getDataInicio() != null) {
                jogo.setDataInicio(jogoAtualizado.getDataInicio());
            }
            if (jogoAtualizado.getDataConclusao() != null) {
                jogo.setDataConclusao(jogoAtualizado.getDataConclusao());
            }
            if (jogoAtualizado.getDataInicio() != null || jogoAtualizado.getDataConclusao() != null) {
                sincronizarCadastro(jogo);
            } else if (jogoAtualizado.getStatus() != null) {
                aplicarStatus(jogo, jogoAtualizado.getStatus());
            }
            if (jogoAtualizado.getHorasJogadas() != null) {
                jogo.setHorasJogadas(jogoAtualizado.getHorasJogadas());
                sincronizarHoras(jogo);
            }
            validar(jogo);

            return jogoRepository.save(jogo);
        });
    }

    @Transactional
    public boolean deletarJogo(Long id) {
        return buscarJogoPorId(id).map(jogo -> {
            jogoRepository.delete(jogo);
            return true;
        }).orElse(false);
    }

    public Jogo importarJogoDaRawg(Integer rawgId, StatusJogo status, Boolean favorito) throws IOException, InterruptedException {
        if (jogoRepository.existsByRawgIdAndUsuarioId(rawgId, usuario.id())) {
            throw new JogoJaImportadoException("Este jogo já foi importado para a biblioteca.");
        }


        JogoRawgDTO jogoRawg = rawgService.buscarJogoPorId(rawgId);

        Jogo jogo = new Jogo();

        jogo.setUsuarioId(usuario.id());
        jogo.setRawgId(rawgId);
        jogo.setNome(jogoRawg.getNome());
        jogo.setCapaUrl(jogoRawg.getCapaUrl());
        jogo.setGenero(jogoRawg.getGeneros());
        jogo.setPlataforma(jogoRawg.getPlataformas());
        aplicarStatus(jogo, status);
        jogo.setFavorito(favorito);

        return jogoRepository.save(jogo);
    }

    public Page<Jogo> filtrarJogos(StatusJogo status, Boolean favorito, String nome,
                                   String genero, String plataforma, Pageable pageable) {
        Jogo filtro = new Jogo();
        filtro.setUsuarioId(usuario.id());
        filtro.setStatus(status);
        filtro.setFavorito(favorito);
        filtro.setNome(normalizar(nome));
        filtro.setGenero(normalizar(genero));
        filtro.setPlataforma(normalizar(plataforma));

        ExampleMatcher matcher = ExampleMatcher.matchingAll()
                .withIgnoreCase()
                .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING);
        return jogoRepository.findAll(Example.of(filtro, matcher), pageable);
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }

    public Optional<Jogo> atualizarStatus(Long id, StatusJogo status) {
        return jogoRepository.findByIdAndUsuarioId(id, usuario.id()).map(jogo -> {
            aplicarStatus(jogo, status);
            return jogoRepository.save(jogo);
        });
    }

    public Optional<Jogo> atualizarFavorito(Long id, Boolean favorito) {
        return jogoRepository.findByIdAndUsuarioId(id, usuario.id()).map(jogo -> {
            jogo.setFavorito(favorito);
            return jogoRepository.save(jogo);
        });
    }

    @Transactional
    public Optional<Jogo> atualizarProgresso(Long id, ProgressoJogoDTO progresso) {
        return jogoRepository.findForUpdateByIdAndUsuarioId(id, usuario.id()).map(jogo -> {
            if (progresso.horasJogadas() != null) {
                jogo.setHorasJogadas(progresso.horasJogadas());
            } else if (progresso.horasAdicionais() != null) {
                jogo.setHorasJogadas(jogo.getHorasJogadas().add(progresso.horasAdicionais()));
            }
            if (progresso.dataInicio() != null) {
                jogo.setDataInicio(progresso.dataInicio());
            }
            if (progresso.dataConclusao() != null) {
                jogo.setDataConclusao(progresso.dataConclusao());
            }
            if (progresso.dataInicio() != null || progresso.dataConclusao() != null) {
                jogo.setStatus(jogo.getDataConclusao() == null ? StatusJogo.JOGANDO : StatusJogo.ZERADO);
            }
            if (progresso.horasJogadas() != null || progresso.horasAdicionais() != null) {
                sincronizarHoras(jogo);
            }
            validar(jogo);
            return jogoRepository.save(jogo);
        });
    }

    private void validar(Jogo jogo) {
        var erros = validator.validate(jogo);
        if (!erros.isEmpty()) {
            throw new ConstraintViolationException(erros);
        }
    }

    public Optional<Jogo> vincularRawg(Long id, Integer rawgId) throws IOException, InterruptedException {
        var local = jogoRepository.findByIdAndUsuarioId(id, usuario.id());
        if (local.isEmpty()) {
            return Optional.empty();
        }
        Jogo jogo = local.get();
        if (jogo.getRawgId() != null || jogoRepository.existsByRawgIdAndUsuarioId(rawgId, usuario.id())) {
            throw new JogoJaImportadoException("O jogo local ou o ID da RAWG já possui vínculo.");
        }
        JogoRawgDTO dados = rawgService.buscarJogoPorId(rawgId);
        jogo.setRawgId(rawgId);
        if (dados.getCapaUrl() != null && !dados.getCapaUrl().isBlank()) {
            jogo.setCapaUrl(dados.getCapaUrl());
        }
        if (jogo.getGenero() == null || jogo.getGenero().isBlank()) {
            jogo.setGenero(dados.getGeneros());
        }
        if (jogo.getPlataforma() == null || jogo.getPlataforma().isBlank()) {
            jogo.setPlataforma(dados.getPlataformas());
        }
        validar(jogo);
        return Optional.of(jogoRepository.save(jogo));
    }

    public Optional<Jogo> atualizarAvaliacao(Long id, AvaliacaoJogoDTO avaliacao) {
        return jogoRepository.findByIdAndUsuarioId(id, usuario.id()).map(jogo -> {

            if (avaliacao.getNotaPessoal() != null) {
                jogo.setNotaPessoal(avaliacao.getNotaPessoal());
            }

            if (avaliacao.getComentario() != null) {
                jogo.setComentario(avaliacao.getComentario());
            }

            return jogoRepository.save(jogo);
        });
    }
}
