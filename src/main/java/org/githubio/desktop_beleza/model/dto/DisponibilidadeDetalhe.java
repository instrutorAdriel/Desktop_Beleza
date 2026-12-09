package org.githubio.desktop_beleza.model.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class DisponibilidadeDetalhe {
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private int idDisponibilidade;
    private LocalDate data;
    private LocalTime horaInicio;
    private LocalTime horaFim;
    private int totalVagas;
    private int vagasOcupadas;
    private int idUnidade;
    private String nomeUnidade;
    private int idProduto;
    private String nomeProcedimento;
    private int idTurma;
    private String nomeTurma;

    public DisponibilidadeDetalhe(int idDisponibilidade, LocalDate data, LocalTime horaInicio, LocalTime horaFim,
                                  int totalVagas, int vagasOcupadas, int idUnidade, String nomeUnidade,
                                  int idProduto, String nomeProcedimento, int idTurma, String nomeTurma) {
        this.idDisponibilidade = idDisponibilidade;
        this.data = data;
        this.horaInicio = horaInicio;
        this.horaFim = horaFim;
        this.totalVagas = totalVagas;
        this.vagasOcupadas = vagasOcupadas;
        this.idUnidade = idUnidade;
        this.nomeUnidade = nomeUnidade;
        this.idProduto = idProduto;
        this.nomeProcedimento = nomeProcedimento;
        this.idTurma = idTurma;
        this.nomeTurma = nomeTurma;
    }

    public String getDataFormatada() {
        return data != null ? data.format(FORMATO_DATA) : "";
    }

    public String getHorarioFormatado() {
        if (horaInicio == null || horaFim == null) return "";
        return horaInicio.format(FORMATO_HORA) + " - " + horaFim.format(FORMATO_HORA);
    }

    public int getVagasRestantes() {
        return totalVagas;
    }

    public int getCapacidadeTotal() {
        return totalVagas + vagasOcupadas;
    }

    public String getVagasFormatadas() {
        return vagasOcupadas + " / " + getCapacidadeTotal();
    }

    public int getIdDisponibilidade() { return idDisponibilidade; }
    public LocalDate getData() { return data; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public LocalTime getHoraFim() { return horaFim; }
    public int getTotalVagas() { return totalVagas; }
    public int getVagasOcupadas() { return vagasOcupadas; }
    public int getIdUnidade() { return idUnidade; }
    public String getNomeUnidade() { return nomeUnidade; }
    public int getIdProduto() { return idProduto; }
    public String getNomeProcedimento() { return nomeProcedimento; }
    public int getIdTurma() { return idTurma; }
    public String getNomeTurma() { return nomeTurma; }
}