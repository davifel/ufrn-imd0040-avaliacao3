package cinema.dominio;

import cinema.enums.FormaPagamento;
import cinema.excecoes.DadosInvalidosException;

/**
 * Pagamento de uma compra. Classe abstrata — polimorfismo #2:
 * cada forma de pagamento calcula o total cobrado com sua própria regra.
 */
public abstract class Pagamento {
    private final double valorBase;

    protected Pagamento(double valorBase) {
        if (valorBase < 0)
            throw new DadosInvalidosException("Valor do pagamento não pode ser negativo.");
        this.valorBase = valorBase;
    }

    public abstract FormaPagamento forma();

    /** Total efetivamente cobrado sobre o valor base. */
    public abstract double calcularTotal();

    public abstract String descricao();

    /** Arredonda para centavos (meio para cima), evitando resíduos de ponto flutuante. */
    protected static double centavos(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    public double getValorBase() {
        return valorBase;
    }
}
