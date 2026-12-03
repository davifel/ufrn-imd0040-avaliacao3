package cinema.dominio;

import cinema.enums.Produto;
import cinema.excecoes.DadosInvalidosException;
import cinema.excecoes.OperacaoNaoPermitidaException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Combo promocional pipoca + refrigerante com período de validade. */
public class Combo {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final String nome;
    private final ItemLanchonete pipoca;
    private final ItemLanchonete refrigerante;
    private double precoPromocional;
    private LocalDate inicio;
    private LocalDate fim;

    public Combo(String nome, ItemLanchonete pipoca, ItemLanchonete refrigerante,
                 double preco, LocalDate inicio, LocalDate fim) {
        if (nome == null || nome.isBlank())
            throw new DadosInvalidosException("Nome do combo é obrigatório.");
        if (pipoca == null || pipoca.getProduto() != Produto.PIPOCA
                || refrigerante == null || refrigerante.getProduto() != Produto.REFRIGERANTE)
            throw new OperacaoNaoPermitidaException("Combo deve conter uma pipoca e um refrigerante.");
        this.nome = nome.trim();
        this.pipoca = pipoca;
        this.refrigerante = refrigerante;
        redefinirPromocao(preco, inicio, fim);
    }

    /** Regras: período válido e preço promocional menor que a soma dos itens avulsos. */
    public void redefinirPromocao(double preco, LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null || fim.isBefore(inicio))
            throw new DadosInvalidosException("Período promocional inválido (fim antes do início).");
        if (preco <= 0)
            throw new DadosInvalidosException("Preço do combo deve ser positivo.");
        if (preco >= precoAvulso())
            throw new OperacaoNaoPermitidaException(String.format(
                    "Combo deve custar menos que os itens avulsos (R$ %.2f).", precoAvulso()));
        this.precoPromocional = preco;
        this.inicio = inicio;
        this.fim = fim;
    }

    public boolean estaAtivo(LocalDate hoje) {
        return !hoje.isBefore(inicio) && !hoje.isAfter(fim);
    }

    public double precoAvulso() {
        return pipoca.getPreco() + refrigerante.getPreco();
    }

    /** Quanto o cliente economiza em relação aos itens avulsos (nunca negativo). */
    public double economia() {
        return Math.max(0, precoAvulso() - precoPromocional);
    }

    public String getNome() { return nome; }
    public double getPreco() { return precoPromocional; }
    public ItemLanchonete getPipoca() { return pipoca; }
    public ItemLanchonete getRefrigerante() { return refrigerante; }
    public LocalDate getInicio() { return inicio; }
    public LocalDate getFim() { return fim; }

    @Override
    public String toString() {
        return String.format("%s (pipoca %s + refri %s) R$ %.2f | válido %s a %s",
                nome, pipoca.getTamanho(), refrigerante.getTamanho(), precoPromocional,
                inicio.format(DATA), fim.format(DATA));
    }
}
