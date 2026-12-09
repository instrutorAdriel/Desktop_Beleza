package org.githubio.desktop_beleza.model;

import org.githubio.desktop_beleza.model.enums.SituacaoAgendamento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Agendamento {
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private int id;
    private LocalDateTime data_hora_agendamento;
    private Produto produto;
    private Modelo modelo;
    private SituacaoAgendamento situacao;

    public Agendamento(int id, LocalDateTime data_hora_agendamento, SituacaoAgendamento situacao, Modelo modelo, Produto produto) {
        this.id = id;
        this.data_hora_agendamento = data_hora_agendamento;
        this.situacao = situacao;
        this.modelo = modelo;
        this.produto = produto;
    }

    public Agendamento(int id, LocalDate data_agendamento, LocalTime hora_agendamento, SituacaoAgendamento situacao, Modelo modelo, Produto produto) {
        this.id = id;
        this.data_hora_agendamento = LocalDateTime.of(data_agendamento, hora_agendamento);
        this.situacao = situacao;
        this.modelo = modelo;
        this.produto = produto;
    }

    public String getDataHoraFormatada() {
        return data_hora_agendamento.format(FORMATO);
    }

    public String getDataFormatada() {
        return data_hora_agendamento.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public String getHoraFormatada() {
        return data_hora_agendamento.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public LocalDateTime getData_hora_agendamento() { return data_hora_agendamento; }
    public void setData_hora_agendamento(LocalDateTime data_hora_agendamento) { this.data_hora_agendamento = data_hora_agendamento; }

    public LocalDate getData_agendamento() {
        return data_hora_agendamento.toLocalDate();
    }

    public LocalTime getHora_agendamento() {
        return data_hora_agendamento.toLocalTime();
    }

    public Produto getProduto() { return produto; }
    public void setProduto(Produto produto) { this.produto = produto; }

    public Modelo getModelo() { return modelo; }
    public void setModelo(Modelo modelo) { this.modelo = modelo; }

    public SituacaoAgendamento getSituacao() { return situacao; }
    public void setSituacao(SituacaoAgendamento situacao) { this.situacao = situacao; }
}