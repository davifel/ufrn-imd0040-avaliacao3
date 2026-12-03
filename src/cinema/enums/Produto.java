package cinema.enums;

/** Produtos vendidos na lanchonete, com preço base do tamanho P. */
public enum Produto {
    PIPOCA("Pipoca", 10.0),
    REFRIGERANTE("Refrigerante", 7.0);

    private final String nome;
    private final double precoBase;

    Produto(String nome, double precoBase) {
        this.nome = nome;
        this.precoBase = precoBase;
    }

    public double getPrecoBase() {
        return precoBase;
    }

    @Override
    public String toString() {
        return nome;
    }
}
