package com.bruna.gamelib.exception;

import com.bruna.gamelib.dto.RespostaErro;
import jakarta.validation.ConstraintViolationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class TratadorDeErros {

    @ExceptionHandler(JogoJaImportadoException.class)
    public ResponseEntity<RespostaErro> tratarJogoJaImportado(JogoJaImportadoException erro) {
        RespostaErro resposta = new RespostaErro(
                409,
                "Conflito",
                erro.getMessage()
        );

        return ResponseEntity.status(409).body(resposta);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<RespostaErro> tratarParametroInvalido(MethodArgumentTypeMismatchException erro) {
        String mensagem = "Algum parametro enviado esta em formato invalido.";

        if ("status".equals(erro.getName())) {
            mensagem = "Status invalido. Use: QUERO_JOGAR, JOGANDO, JOGADO, ZERADO ou ABANDONADO.";
        }

        RespostaErro resposta = new RespostaErro(
                400,
                "Parametro invalido",
                mensagem
        );

        return ResponseEntity.badRequest().body(resposta);
    }

    @ExceptionHandler(PaginacaoInvalidaException.class)
    public ResponseEntity<RespostaErro> tratarPaginacao(PaginacaoInvalidaException erro) {
        return ResponseEntity.badRequest().body(new RespostaErro(400, "Paginação inválida", erro.getMessage()));
    }

    @ExceptionHandler(RawgIndisponivelException.class)
    public ResponseEntity<RespostaErro> tratarRawgIndisponivel(RawgIndisponivelException erro) {
        return ResponseEntity.status(503).body(new RespostaErro(503, "RAWG indisponível", erro.getMessage()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<RespostaErro> tratarStatus(ResponseStatusException erro) {
        int codigo = erro.getStatusCode().value();
        return ResponseEntity.status(codigo).body(new RespostaErro(codigo, erro.getStatusCode().toString(), erro.getReason()));
    }

    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ResponseEntity<RespostaErro> tratarConflito() {
        return ResponseEntity.status(409).body(new RespostaErro(409, "Conflito", "Registro duplicado ou incompatível."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RespostaErro> tratarErroGenerico(Exception erro) {
        RespostaErro resposta = new RespostaErro(
                500,
                "Erro interno",
                "Ocorreu um erro inesperado no servidor."
        );

        return ResponseEntity.status(500).body(resposta);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RespostaErro> tratarValidacao(MethodArgumentNotValidException erro) {
        var campo = erro.getBindingResult().getFieldError();
        return dadosInvalidos(campo == null ? "Verifique os campos enviados." : campo.getField() + ": " + campo.getDefaultMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<RespostaErro> tratarRestricao(ConstraintViolationException erro) {
        var campo = erro.getConstraintViolations().iterator().next();
        return dadosInvalidos(campo.getPropertyPath() + ": " + campo.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RespostaErro> tratarCorpoInvalido() {
        return dadosInvalidos("Confira o JSON, os tipos dos campos e as datas no formato AAAA-MM-DD.");
    }

    private ResponseEntity<RespostaErro> dadosInvalidos(String mensagem) {
        return ResponseEntity.badRequest().body(new RespostaErro(400, "Dados inválidos", mensagem));
    }
}
