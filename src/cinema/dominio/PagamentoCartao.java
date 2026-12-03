package cinema.dominio;

import cinema.enums.FormaPagamento;
import cinema.excecoes.DadosInvalidosException;

/** Cartão: de 1 a 6 parcelas; parcelado tem acréscimo de 3%. */
public class PagamentoCartao extends Pagamento {
    public static final int MAX_PARCELAS = 6;
    public static final double ACRESCIMO_PARCELADO = 0.03;

    private final int parcelas;

    public PagamentoCartao(double valorBase, int parcelas) {
        super(valorBase);
        if (parcelas < 1 || parcelas > MAX_PARCELAS)
            throw new DadosInvalidosException("Cartão permite de 1 a " + MAX_PARCELAS + " parcelas.");
        this.parcelas = parcelas;
    }

    public int getParcelas() {
        return parcelas;
    }

    public double valorParcela() {
        return calcularTotal() / parcelas;
    }

    @Override
    public FormaPagamento forma() {
        return FormaPagamento.CARTAO;
    }

    @Override
    public double calcularTotal() {
        return centavos(parcelas > 1 ? getValorBase() * (1 + ACRESCIMO_PARCELADO) : getValorBase());
    }

    @Override
    public String descricao() {
        return parcelas == 1 ? "Cartão à vista"
                : String.format("Cartão em %dx de R$ %.2f (3%% de acréscimo)", parcelas, valorParcela());
    }
}
