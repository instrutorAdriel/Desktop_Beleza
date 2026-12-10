package org.githubio.desktop_beleza.model;

public class ProdutoUnidade {
    private int id_produto_unidade;
    private Unidade unidade;
    private Produto produto;

    public ProdutoUnidade() {}

    public ProdutoUnidade(Unidade unidade, Produto produto) {
        this.unidade = unidade;
        this.produto = produto;
    }

    public ProdutoUnidade(int id_produto_unidade, Unidade unidade, Produto produto) {
        this.id_produto_unidade = id_produto_unidade;
        this.unidade = unidade;
        this.produto = produto;
    }

    public int getId_produto_unidade() {
        return id_produto_unidade;
    }

    public Unidade getUnidade() {
        return unidade;
    }

    public void setUnidade(Unidade unidade) {
        this.unidade = unidade;
    }

    public Produto getProduto() {
        return produto;
    }

    public void setProduto(Produto produto) {
        this.produto = produto;
    }
}
