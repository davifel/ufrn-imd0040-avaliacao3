package cinema.enums;

/**
 * Ciclo de vida de um filme: PREVENDA → EXIBICAO → FINALIZADO.
 * Um filme pode ser finalizado direto da pré-venda, mas nunca volta atrás.
 */
public enum StatusFilme {
    PREVENDA("Pré-venda"),
    EXIBICAO("Em exibição"),
    FINALIZADO("Finalizado");

    private final String nome;

    StatusFilme(String nome) {
        this.nome = nome;
    }

    public boolean podeMudarPara(StatusFilme novo) {
        return switch (this) {
            case PREVENDA -> novo == EXIBICAO || novo == FINALIZADO;
            case EXIBICAO -> novo == FINALIZADO;
            case FINALIZADO -> false;
        };
    }

    @Override
    public String toString() {
        return nome;
    }
}
