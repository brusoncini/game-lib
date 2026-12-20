package com.bruna.gamelib.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public class AvaliacaoJogoDTO {
    @Min(value = 0, message = "A nota mínima é 0.")
    @Max(value = 10, message = "A nota máxima é 10.")
    private Integer notaPessoal;
    @Size(max = 1000, message = "O comentário deve ter até 1000 caracteres.")
    private String comentario;

    public Integer getNotaPessoal() {
        return notaPessoal;
    }

    public void setNotaPessoal(Integer notaPessoal) {
        this.notaPessoal = notaPessoal;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario;
    }
}
