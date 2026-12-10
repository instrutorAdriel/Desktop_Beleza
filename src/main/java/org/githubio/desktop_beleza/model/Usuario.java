package org.githubio.desktop_beleza.model;

public class Usuario {
    private int id_usuario;
    private String nome_usuario;
    private String email;
    private String senha;
    private char situacao = 'A'; // A = ativo e D = desativado

    public Usuario() {}

    public Usuario(int id_usuario, String nome_usuario, String email, String senha, char situacao) {
        this.id_usuario = id_usuario;
        this.nome_usuario = nome_usuario;
        this.email = email;
        this.senha = senha;
        this.situacao = situacao;
    }

    public String getSituacaoFormatada() {
        return this.situacao == 'A' ? "Ativo" : "Desativado";
    }

    public int getId_usuario() {
        return id_usuario;
    }

    public void setId_usuario(int id_usuario) {
        this.id_usuario = id_usuario;
    }

    public String getNome_usuario() {
        return nome_usuario;
    }

    public void setNome_usuario(String nome_usuario) {
        this.nome_usuario = nome_usuario;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public char getSituacao() {
        return situacao;
    }

    public void setSituacao(char situacao) {
        this.situacao = situacao;
    }

    @Override
    public String toString() {
        return nome_usuario;
    }
}
