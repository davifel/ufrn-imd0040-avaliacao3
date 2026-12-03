package cinema.dominio;

import cinema.enums.Produto;
import cinema.enums.Tamanho;
import cinema.excecoes.EntidadeNaoEncontradaException;
import cinema.excecoes.OperacaoNaoPermitidaException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Cardápio da lanchonete: preços por produto/tamanho e combos promocionais. */
public class Lanchonete {
    private final Map<String, ItemLanchonete> itens = new LinkedHashMap<>();
    private final List<Combo> combos = new ArrayList<>();

    /** Cria o cardápio com os preços padrão (preço base do produto × fator do tamanho). */
    public Lanchonete() {
        for (Produto p : Produto.values())
            for (Tamanho t : Tamanho.values())
                itens.put(chave(p, t), new ItemLanchonete(p, t, p.getPrecoBase() * t.getFator()));
    }

    private static String chave(Produto p, Tamanho t) {
        return p + "-" + t;
    }

    public ItemLanchonete buscar(Produto p, Tamanho t) {
        return itens.get(chave(p, t));
    }

    public List<ItemLanchonete> listarItens() {
        return new ArrayList<>(itens.values());
    }

    /** Regra: o preço deve respeitar a escala de tamanhos (P ≤ M ≤ G). */
    public void alterarPreco(Produto p, Tamanho t, double preco) {
        Tamanho[] ts = Tamanho.values();
        int i = t.ordinal();
        if (i > 0 && preco < buscar(p, ts[i - 1]).getPreco())
            throw new OperacaoNaoPermitidaException(String.format("%s %s não pode custar menos que o tamanho %s (R$ %.2f).",
                    p, t, ts[i - 1], buscar(p, ts[i - 1]).getPreco()));
        if (i < ts.length - 1 && preco > buscar(p, ts[i + 1]).getPreco())
            throw new OperacaoNaoPermitidaException(String.format("%s %s não pode custar mais que o tamanho %s (R$ %.2f).",
                    p, t, ts[i + 1], buscar(p, ts[i + 1]).getPreco()));
        buscar(p, t).setPreco(preco);
    }

    /** Regra: não pode haver dois combos com o mesmo nome. */
    public void adicionarCombo(Combo combo) {
        boolean repetido = combos.stream().anyMatch(c -> c.getNome().equalsIgnoreCase(combo.getNome()));
        if (repetido)
            throw new OperacaoNaoPermitidaException("Já existe um combo chamado \"" + combo.getNome() + "\".");
        combos.add(combo);
    }

    public Combo buscarCombo(int indice) {
        if (indice < 0 || indice >= combos.size())
            throw new EntidadeNaoEncontradaException("Combo de índice " + indice + " não existe.");
        return combos.get(indice);
    }

    public void removerCombo(int indice) {
        combos.remove(buscarCombo(indice));
    }

    public List<Combo> combosAtivos(LocalDate hoje) {
        return combos.stream().filter(c -> c.estaAtivo(hoje)).toList();
    }

    public List<Combo> listarCombos() {
        return Collections.unmodifiableList(combos);
    }
}
