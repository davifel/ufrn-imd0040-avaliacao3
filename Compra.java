import java.util.*;
public class Compra {
    public enum Estado { INICIADA, AGUARDANDO_PAGAMENTO, PAGA, CANCELADA }
    private final Usuario comprador; private final List<Ingresso> ingressos=new ArrayList<>();
    private final List<ItemLanchonete> lanches=new ArrayList<>(); private double descontoCombo;
    private Estado estado=Estado.INICIADA;
    private Pagamento pagamento; private double totalPago;
    public Compra(Usuario u){if(u==null)throw new IllegalArgumentException("Usuário obrigatório.");comprador=u;}
    public void adicionarIngresso(Ingresso i){exigirAberta();ingressos.add(i);}
    public void adicionarLanche(ItemLanchonete i){exigirAberta();lanches.add(i);}
    public void aplicarDescontoCombo(double d){exigirAberta();if(d<0)throw new IllegalArgumentException("Desconto inválido.");descontoCombo+=d;}
    public double subtotal(){return ingressos.stream().mapToDouble(Ingresso::subtotal).sum()+lanches.stream().mapToDouble(ItemLanchonete::getPreco).sum();}
    public double totalBase(){return Math.max(0,subtotal()-descontoCombo);}
    public void aguardarPagamento(){if(estado!=Estado.INICIADA)throw new IllegalStateException("Transição de compra inválida.");if(ingressos.isEmpty() && lanches.isEmpty())throw new IllegalStateException("A compra precisa conter ao menos um item.");estado=Estado.AGUARDANDO_PAGAMENTO;}
    public double pagar(Pagamento p){if(estado!=Estado.AGUARDANDO_PAGAMENTO)throw new IllegalStateException("Compra não está aguardando pagamento.");pagamento=p;totalPago=p.calcularTotal();estado=Estado.PAGA;return totalPago;}
    public void cancelar(){if(estado==Estado.PAGA)throw new IllegalStateException("Compra paga não pode ser cancelada por esta operação.");estado=Estado.CANCELADA;}
    private void exigirAberta(){if(estado!=Estado.INICIADA)throw new IllegalStateException("Compra não está aberta.");}
    public Estado getEstado(){return estado;} public Usuario getComprador(){return comprador;} public Pagamento getPagamento(){return pagamento;} public double getTotalPago(){return totalPago;}
    public List<Ingresso> getIngressos(){return Collections.unmodifiableList(ingressos);}
    public List<ItemLanchonete> getLanches(){return Collections.unmodifiableList(lanches);}
}
