package cinema.enums;

/** Formas de pagamento aceitas (cada uma tem sua subclasse de Pagamento). */
public enum FormaPagamento {
    A_VISTA("À vista"),
    CARTAO("Cartão");

    private final String nome;

    FormaPagamento(String nome) {
        this.nome = nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}
