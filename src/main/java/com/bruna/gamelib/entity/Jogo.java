package com.bruna.gamelib.entity;

import com.bruna.gamelib.enums.StatusJogo;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.validator.constraints.URL;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class Jogo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY)
    private Long id;

    @JsonIgnore
    private Long usuarioId;

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }

    private Integer rawgId;

    @Column(length = 1000)
    @Size(max = 1000, message = "O comentário deve ter até 1000 caracteres.")
    private String comentario;

    @NotBlank(message = "Informe o nome do jogo.")
    @Size(max = 255)
    private String nome;
    @Size(max = 255)
    private String genero;
    @Size(max = 255)
    private String plataforma;
    private Boolean favorito;
    @Min(value = 0, message = "A nota mínima é 0.")
    @Max(value = 10, message = "A nota máxima é 10.")
    private Integer notaPessoal;

    @Enumerated(EnumType.STRING)
    private StatusJogo status;

    @URL(regexp = "https?://.+", message = "Informe uma URL HTTP ou HTTPS para a capa.")
    @Size(max = 2048)
    @Column(length = 2048)
    private String capaUrl;

    @PositiveOrZero(message = "As horas jogadas não podem ser negativas.")
    @Digits(integer = 7, fraction = 2, message = "Use até 7 dígitos inteiros e 2 casas decimais.")
    @ColumnDefault("0")
    @Column(precision = 9, scale = 2, nullable = false)
    private BigDecimal horasJogadas;

    @PastOrPresent(message = "A data de início não pode ser futura.")
    private LocalDate dataInicio;

    @PastOrPresent(message = "A data de conclusão não pode ser futura.")
    private LocalDate dataConclusao;

    @JsonIgnore
    @AssertTrue(message = "A conclusão não pode ser anterior ao início.")
    public boolean isOrdemDatasValida() {
        return dataInicio == null || dataConclusao == null || !dataConclusao.isBefore(dataInicio);
    }

    @PrePersist
    private void inicializarHoras() {
        if (horasJogadas == null) {
            horasJogadas = BigDecimal.ZERO;
        }
    }

    public String getCapaUrl() {
        return capaUrl;
    }

    public void setCapaUrl(String capaUrl) {
        this.capaUrl = capaUrl;
    }

    public BigDecimal getHorasJogadas() {
        return horasJogadas;
    }

    public void setHorasJogadas(BigDecimal horasJogadas) {
        this.horasJogadas = horasJogadas;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    public LocalDate getDataConclusao() {
        return dataConclusao;
    }

    public void setDataConclusao(LocalDate dataConclusao) {
        this.dataConclusao = dataConclusao;
    }

    public Jogo() {
    }

    public Jogo(Long id, Integer rawgId, String nome, String genero, String plataforma,
                Boolean favorito, StatusJogo status, Integer notaPessoal, String comentario) {
        this.id = id;
        this.rawgId = rawgId;
        this.nome = nome;
        this.genero = genero;
        this.plataforma = plataforma;
        this.favorito = favorito;
        this.status = status;
        this.notaPessoal = notaPessoal;
        this.comentario = comentario;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getRawgId() {
        return rawgId;
    }

    public void setRawgId(Integer rawgId) {
        this.rawgId = rawgId;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public String getPlataforma() {
        return plataforma;
    }

    public void setPlataforma(String plataforma) {
        this.plataforma = plataforma;
    }

    public Boolean getFavorito() {
        return favorito;
    }

    public void setFavorito(Boolean favorito) {
        this.favorito = favorito;
    }

    public Integer getNotaPessoal() {
        return notaPessoal;
    }

    public void setNotaPessoal(Integer notaPessoal) {
        this.notaPessoal = notaPessoal;
    }

    public StatusJogo getStatus() {
        return status;
    }

    public void setStatus(StatusJogo status) {
        this.status = status;
    }
}
