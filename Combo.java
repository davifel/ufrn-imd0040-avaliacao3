import java.time.LocalDate;
public class Combo {
    private final String nome; private final ItemLanchonete pipoca,refrigerante;
    private double precoPromocional; private LocalDate inicio,fim;
    public Combo(String nome,ItemLanchonete pipoca,ItemLanchonete refrigerante,double preco,LocalDate inicio,LocalDate fim){
        if(nome==null||nome.isBlank()||pipoca.getProduto()!=ItemLanchonete.Produto.PIPOCA||refrigerante.getProduto()!=ItemLanchonete.Produto.REFRIGERANTE)
            throw new IllegalArgumentException("Combo deve conter pipoca e refrigerante.");
        this.nome=nome;this.pipoca=pipoca;this.refrigerante=refrigerante;redefinirPromocao(preco,inicio,fim);
    }
    public void redefinirPromocao(double preco,LocalDate inicio,LocalDate fim){
        if(preco<=0||inicio==null||fim==null||fim.isBefore(inicio))throw new IllegalArgumentException("Preço ou período promocional inválido.");
        this.precoPromocional=preco;this.inicio=inicio;this.fim=fim;
    }
    public boolean estaAtivo(LocalDate hoje){return !hoje.isBefore(inicio)&&!hoje.isAfter(fim);}
    public double getPreco(){return precoPromocional;} public String getNome(){return nome;}
    public ItemLanchonete getPipoca(){return pipoca;} public ItemLanchonete getRefrigerante(){return refrigerante;} public LocalDate getInicio(){return inicio;} public LocalDate getFim(){return fim;}
    @Override public String toString(){return nome+" ("+pipoca.getTamanho()+"/"+refrigerante.getTamanho()+") R$ "+String.format("%.2f",precoPromocional)+" válido "+inicio+" a "+fim;}
}
