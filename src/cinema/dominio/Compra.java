package cinema.dominio;

import cinema.enums.StatusCompra;
import cinema.excecoes.DadosInvalidosException;
import cinema.excecoes.OperacaoNaoPermitidaException;
import cinema.excecoes.TransicaoInvalidaException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Compra de ingressos e/ou lanches — classe de <b>estado dinâmico</b>:
 *
 * <pre>
 *   ABERTA ──► AGUARDANDO_PAGAMENTO ──► PAGA ──► ESTORNADA
 *      │                │
 *      └────────────────┴──► CANCELADA
 * </pre>
 *
 * Não se paga uma compra aberta sem antes fechá-la, não se cancela uma
 * compra paga (ela só pode ser estornada) e estados finais não mudam.
 */
public class Compra {
    private static final Map<StatusCompra, Set<StatusCompra>> TRANSICOES = new EnumMap<>(StatusCompra.class);

    static {
        TRANSICOES.put(StatusCompra.ABERTA, EnumSet.of(StatusCompra.AGUARDANDO_PAGAMENTO, StatusCompra.CANCELADA));
        TRANSICOES.put(StatusCompra.AGUARDANDO_PAGAMENTO, EnumSet.of(StatusCompra.PAGA, StatusCompra.CANCELADA));
        TRANSICOES.put(StatusCompra.PAGA, EnumSet.of(StatusCompra.ESTORNADA));
        TRANSICOES.put(StatusCompra.CANCELADA, EnumSet.noneOf(StatusCompra.class));
        TRANSICOES.put(StatusCompra.ESTORNADA, EnumSet.noneOf(StatusCompra.class));
    }

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final int id;
    private final Usuario comprador;
    private final LocalDateTime dataHora;
    private final List<Ingresso> ingressos = new ArrayList<>();
    private final List<ItemLanchonete> lanches = new ArrayList<>();
    private double desconto;
    private boolean ofertaAplicada;
    private StatusCompra estado = StatusCompra.ABERTA;
    private Pagamento pagamento;
    private double totalPago;

    public Compra(int id, Usuario comprador, LocalDateTime dataHora) {
        if (comprador == null)
            throw new DadosInvalidosException("Compra precisa de um comprador.");
        this.id = id;
        this.comprador = comprador;
        this.dataHora = dataHora;
    }

    // --- itens (só enquanto ABERTA) ---

    public void adicionarIngresso(Ingresso ingresso) {
        exigirAberta();
        ingressos.add(ingresso);
    }

    /** Guarda uma cópia do item: mudanças futuras de preço não afetam a compra. */
    public void adicionarLanche(ItemLanchonete item) {
        exigirAberta();
        lanches.add(item.copia());
    }

    /** Regra: a oferta de combo vale uma única vez por compra. */
    public void aplicarDescontoOferta(double valor) {
        exigirAberta();
        if (ofertaAplicada)
            throw new OperacaoNaoPermitidaException("A oferta de combo já foi aplicada nesta compra.");
        if (valor < 0)
            throw new DadosInvalidosException("Desconto inválido.");
        desconto += Math.round(valor * 100.0) / 100.0;
        ofertaAplicada = true;
    }

    public double subtotal() {
        return ingressos.stream().mapToDouble(Ingresso::subtotal).sum()
                + lanches.stream().mapToDouble(ItemLanchonete::getPreco).sum();
    }

    public double totalBase() {
        return Math.max(0, Math.round((subtotal() - desconto) * 100.0) / 100.0);
    }

    // --- máquina de estados ---

    private void validarTransicao(StatusCompra novo) {
        if (!TRANSICOES.get(estado).contains(novo))
            throw new TransicaoInvalidaException("Não é possível ir de " + estado + " para " + novo
                    + " (compra #" + id + ").");
    }

    private void transicionar(StatusCompra novo) {
        validarTransicao(novo);
        estado = novo;
    }

    private void exigirAberta() {
        if (estado != StatusCompra.ABERTA)
            throw new TransicaoInvalidaException("Compra #" + id + " não está aberta (" + estado + ").");
    }

    /** Regra: só fecha para pagamento se tiver ao menos um item. */
    public void aguardarPagamento() {
        if (ingressos.isEmpty() && lanches.isEmpty())
            throw new OperacaoNaoPermitidaException("A compra precisa ter ao menos um ingresso ou lanche.");
        transicionar(StatusCompra.AGUARDANDO_PAGAMENTO);
    }

    /** Regra: o pagamento tem de cobrir exatamente o total da compra. */
    public double pagar(Pagamento p) {
        validarTransicao(StatusCompra.PAGA);
        if (p == null || Math.abs(p.getValorBase() - totalBase()) > 0.005)
            throw new OperacaoNaoPermitidaException("Valor do pagamento difere do total da compra.");
        estado = StatusCompra.PAGA;
        pagamento = p;
        totalPago = p.calcularTotal();
        return totalPago;
    }

    public void cancelar() {
        transicionar(StatusCompra.CANCELADA);
    }

    public void estornar() {
        transicionar(StatusCompra.ESTORNADA);
    }

    public boolean emAberto() {
        return estado == StatusCompra.ABERTA || estado == StatusCompra.AGUARDANDO_PAGAMENTO;
    }

    /** Usado pela persistência para reconstruir uma compra já paga/estornada. */
    public static Compra restaurar(int id, Usuario comprador, LocalDateTime dataHora, StatusCompra estado,
                                   double desconto, boolean ofertaAplicada, List<Ingresso> ingressos,
                                   List<ItemLanchonete> lanches, Pagamento pagamento, double totalPago) {
        Compra c = new Compra(id, comprador, dataHora);
        c.ingressos.addAll(ingressos);
        c.lanches.addAll(lanches);
        c.desconto = desconto;
        c.ofertaAplicada = ofertaAplicada;
        c.estado = estado;
        c.pagamento = pagamento;
        c.totalPago = totalPago;
        return c;
    }

    // --- acesso ---

    public int getId() { return id; }
    public Usuario getComprador() { return comprador; }
    public LocalDateTime getDataHora() { return dataHora; }
    public List<Ingresso> getIngressos() { return Collections.unmodifiableList(ingressos); }
    public List<ItemLanchonete> getLanches() { return Collections.unmodifiableList(lanches); }
    public double getDesconto() { return desconto; }
    public boolean isOfertaAplicada() { return ofertaAplicada; }
    public StatusCompra getEstado() { return estado; }
    public Pagamento getPagamento() { return pagamento; }
    public double getTotalPago() { return totalPago; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(String.format("Compra #%d | %s | %s | %s",
                id, estado, comprador.getEmail(), dataHora == null ? "-" : dataHora.format(FMT)));
        for (Ingresso i : ingressos)
            sb.append("\n   ").append(i);
        for (ItemLanchonete l : lanches)
            sb.append("\n   ").append(l);
        if (desconto > 0)
            sb.append(String.format("%n   Desconto da oferta: R$ %.2f", desconto));
        if (pagamento != null)
            sb.append(String.format("%n   %s | total pago R$ %.2f", pagamento.descricao(), totalPago));
        else
            sb.append(String.format("%n   Total: R$ %.2f", totalBase()));
        return sb.toString();
    }
}
