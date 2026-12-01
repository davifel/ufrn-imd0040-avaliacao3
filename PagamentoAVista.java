public class PagamentoAVista extends Pagamento {
    public PagamentoAVista(double valor){super(valor);}
    @Override public double calcularTotal(){return valorBase*0.90;}
    @Override public String descricao(){return "À vista (10% de desconto)";}
}
