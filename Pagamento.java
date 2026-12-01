public class Pagamento {
    protected final double valorBase;
    public Pagamento(double valor){if(valor<0)throw new IllegalArgumentException("Valor inválido.");valorBase=valor;}
    public double calcularTotal(){return valorBase;}
    public String descricao(){return "Pagamento padrão";}
    public final double getValorBase(){return valorBase;}
}
