package cinema.dominio;

import cinema.enums.Produto;
import cinema.enums.Tamanho;
import cinema.excecoes.DadosInvalidosException;

/** Produto da lanchonete num tamanho, com preço. */
public class ItemLanchonete {
    private final Produto produto;
    private final Tamanho tamanho;
    private double preco;

    public ItemLanchonete(Produto produto, Tamanho tamanho, double preco) {
        if (produto == null || tamanho == null)
            throw new DadosInvalidosException("Produto e tamanho são obrigatórios.");
        this.produto = produto;
        this.tamanho = tamanho;
        setPreco(preco);
    }

    /** Cópia com o preço atual — a compra guarda a cópia, não o item do cardápio. */
    public ItemLanchonete copia() {
        return new ItemLanchonete(produto, tamanho, preco);
    }

    public Produto getProduto() { return produto; }
    public Tamanho getTamanho() { return tamanho; }
    public double getPreco() { return preco; }

    public void setPreco(double preco) {
        if (preco <= 0)
            throw new DadosInvalidosException("Preço deve ser positivo.");
        this.preco = preco;
    }

    @Override
    public String toString() {
        return String.format("%s %s - R$ %.2f", produto, tamanho, preco);
    }
}
