public class ItemLanchonete {
    public enum Produto { PIPOCA, REFRIGERANTE }
    public enum Tamanho { P, M, G }
    private final Produto produto; private final Tamanho tamanho; private double preco;
    public ItemLanchonete(Produto produto,Tamanho tamanho,double preco){this.produto=produto;this.tamanho=tamanho;setPreco(preco);}
    public Produto getProduto(){return produto;} public Tamanho getTamanho(){return tamanho;} public double getPreco(){return preco;}
    public void setPreco(double p){if(p<=0)throw new IllegalArgumentException("Preço deve ser positivo.");preco=p;}
    @Override public String toString(){return produto+" "+tamanho+" - R$ "+String.format("%.2f",preco);}
}
