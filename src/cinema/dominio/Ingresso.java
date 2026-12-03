package cinema.dominio;

import cinema.excecoes.DadosInvalidosException;

/** Ingressos de uma compra para uma sessão; o preço é congelado no momento da venda. */
public class Ingresso {
    private final Filme filme;
    private final Sala sala;
    private final int quantidade;
    private final double precoUnitario;

    public Ingresso(Filme filme, Sala sala, int quantidade, double precoUnitario) {
        if (filme == null || sala == null)
            throw new DadosInvalidosException("Ingresso precisa de filme e sessão.");
        if (quantidade <= 0 || precoUnitario <= 0)
            throw new DadosInvalidosException("Quantidade e preço do ingresso devem ser positivos.");
        this.filme = filme;
        this.sala = sala;
        this.quantidade = quantidade;
        this.precoUnitario = precoUnitario;
    }

    public double subtotal() {
        return quantidade * precoUnitario;
    }

    public Filme getFilme() { return filme; }
    public Sala getSala() { return sala; }
    public int getQuantidade() { return quantidade; }
    public double getPrecoUnitario() { return precoUnitario; }

    @Override
    public String toString() {
        return String.format("%d ingresso(s) - %s / sala %d (%s) às %s - R$ %.2f",
                quantidade, filme.getTitulo(), sala.getNumero(), sala.getTipo(), sala.getHorario(), subtotal());
    }
}
