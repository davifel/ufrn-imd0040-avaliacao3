package cinema.dominio;

import cinema.enums.FormaPagamento;

/** Pagamento à vista: 10% de desconto sobre o total. */
public class PagamentoAVista extends Pagamento {
    public static final double DESCONTO = 0.10;

    public PagamentoAVista(double valorBase) {
        super(valorBase);
    }

    @Override
    public FormaPagamento forma() {
        return FormaPagamento.A_VISTA;
    }

    @Override
    public double calcularTotal() {
        return centavos(getValorBase() * (1 - DESCONTO));
    }

    @Override
    public String descricao() {
        return "À vista (10% de desconto)";
    }
}
