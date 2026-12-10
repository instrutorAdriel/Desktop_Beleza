package org.githubio.desktop_beleza.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Disponibilidade {
    private int id_disponibilidade;
    private int total_vagas;
    private ProdutoUnidade produtoUnidade;
    private InstrutorTurma instrutorTurma;
    private LocalTime hora_inicio;
    private LocalTime hora_fim;
    private LocalDate data_disponibilidade;

    private DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public Disponibilidade() {}

    public Disponibilidade(int id_disponibilidade, int total_vagas, ProdutoUnidade produtoUnidade, InstrutorTurma instrutorTurma, LocalTime hora_inicio, LocalTime hora_fim, LocalDate data_disponibilidade) {
        this.id_disponibilidade = id_disponibilidade;
        this.total_vagas = total_vagas;
        this.produtoUnidade = produtoUnidade;
        this.instrutorTurma = instrutorTurma;
        this.hora_inicio = hora_inicio;
        this.hora_fim = hora_fim;
        this.data_disponibilidade = data_disponibilidade;
    }

    public String getHoraFormatada() {
        return hora_inicio.format(FORMATO_HORA) + " - " + hora_fim.format(FORMATO_HORA);
    }

    public String getDataFormatada() {
        return data_disponibilidade.format(FORMATO_DATA);
    }

    public int getId_disponibilidade() {
        return id_disponibilidade;
    }

    public int getTotal_vagas() {
        return total_vagas;
    }

    public void setTotal_vagas(int total_vagas) {
        this.total_vagas = total_vagas;
    }

    public ProdutoUnidade getProdutoUnidade() {
        return produtoUnidade;
    }

    public void setProdutoUnidade(ProdutoUnidade produtoUnidade) {
        this.produtoUnidade = produtoUnidade;
    }

    public InstrutorTurma getInstrutorTurma() {
        return instrutorTurma;
    }

    public void setInstrutorTurma(InstrutorTurma instrutorTurma) {
        this.instrutorTurma = instrutorTurma;
    }

    public LocalTime getHora_inicio() {
        return hora_inicio;
    }

    public void setHora_inicio(LocalTime hora_inicio) {
        this.hora_inicio = hora_inicio;
    }

    public LocalTime getHora_fim() {
        return hora_fim;
    }

    public void setHora_fim(LocalTime hora_fim) {
        this.hora_fim = hora_fim;
    }

    public LocalDate getData_disponibilidade() {
        return data_disponibilidade;
    }

    public void setData_disponibilidade(LocalDate data_disponibilidade) {
        this.data_disponibilidade = data_disponibilidade;
    }
}
