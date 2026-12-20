package com.bruna.gamelib.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProgressoJogoDTO(
        BigDecimal horasJogadas,
        @Positive(message = "Informe um incremento positivo.")
        @Digits(integer = 7, fraction = 2) BigDecimal horasAdicionais,
        LocalDate dataInicio,
        LocalDate dataConclusao) {

    @JsonIgnore
    @AssertTrue(message = "Envie horasJogadas ou horasAdicionais, nunca os dois juntos.")
    public boolean isModoHorasValido() {
        return horasJogadas == null || horasAdicionais == null;
    }
}
