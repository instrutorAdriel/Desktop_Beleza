package org.githubio.desktop_beleza.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class Modelo {
    private int id;
    private String nome;
    private String telefone;
    private String email;
    private LocalDate data_nascimento;

    public Modelo() {}

    public Modelo(String nome, String telefone, String email, LocalDate data_nascimento) {
        this.nome = nome;
        this.telefone = telefone;
        this.email = email;
        this.data_nascimento = data_nascimento;
    }

    public Modelo(int id, String nome, String telefone, String email, LocalDate data_nascimento) {
        this.id = id;
        this.nome = nome;
        this.telefone = telefone;
        this.email = email;
        this.data_nascimento = data_nascimento;
    }

    public String getDataNascimentoFormatada() {
        return this.data_nascimento.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDate getData_nascimento() {return data_nascimento;}
    public void setData_nascimento(LocalDate data_nascimento) {this.data_nascimento = data_nascimento;}

    @Override
    public String toString() {
        return nome;
    }
}