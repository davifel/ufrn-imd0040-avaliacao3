package cinema.enums;

/** Estados pelos quais uma compra passa (ver tabela de transições em Compra). */
public enum StatusCompra {
    ABERTA("Aberta"),
    AGUARDANDO_PAGAMENTO("Aguardando pagamento"),
    PAGA("Paga"),
    CANCELADA("Cancelada"),
    ESTORNADA("Estornada");

    private final String nome;

    StatusCompra(String nome) {
        this.nome = nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}
