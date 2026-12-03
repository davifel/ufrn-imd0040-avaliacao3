package cinema.enums;

/** Tamanhos da lanchonete, com o fator usado no preço padrão. */
public enum Tamanho {
    P(1.0), M(1.5), G(2.0);

    private final double fator;

    Tamanho(double fator) {
        this.fator = fator;
    }

    public double getFator() {
        return fator;
    }
}
