public class Ingresso {
    private final Filme filme; private final Sala sala; private final int quantidade; private final double precoUnitario;
    public Ingresso(Filme filme,Sala sala,int quantidade,double precoUnitario){
        if(filme==null||sala==null||quantidade<=0||precoUnitario<=0)throw new IllegalArgumentException("Dados do ingresso inválidos.");
        this.filme=filme;this.sala=sala;this.quantidade=quantidade;this.precoUnitario=precoUnitario;
    }
    public double subtotal(){return quantidade*precoUnitario;}
    public Filme getFilme(){return filme;} public Sala getSala(){return sala;} public int getQuantidade(){return quantidade;}
    @Override public String toString(){return quantidade+" ingresso(s) - "+filme.getNome()+" / sala "+sala.getNumero()+" - R$ "+String.format("%.2f",subtotal());}
}
