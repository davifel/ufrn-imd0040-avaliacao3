public class PagamentoCartao extends Pagamento {
    private final int parcelas;
    public PagamentoCartao(double valor,int parcelas){super(valor);if(parcelas<1||parcelas>6)throw new IllegalArgumentException("Cartão permite de 1 a 6 parcelas.");this.parcelas=parcelas;}
    @Override public double calcularTotal(){return parcelas>1?valorBase*1.03:valorBase;}
    @Override public String descricao(){return "Cartão em "+parcelas+"x"+(parcelas>1?" (3% de acréscimo)":"");}
}
