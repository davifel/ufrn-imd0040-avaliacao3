/**package cinema.dominio;

import cinema.enums.Genero;
import cinema.enums.Permissao;
import cinema.excecoes.DadosInvalidosException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Cliente: compra ingressos/lanches e recebe recomendações pelos gêneros favoritos.
public class Cliente extends Usuario {
    public static final int MAX_GENEROS = 2;

    private final List<Genero> generosPreferidos;

    public Cliente(String nome, String email, Credencial credencial, List<Genero> generos) {
        super(nome, email, credencial);
        if (generos == null)
            generos = List.of();
        if (generos.size() > MAX_GENEROS)
            throw new DadosInvalidosException("Escolha no máximo " + MAX_GENEROS + " gêneros preferidos.");
        if (new HashSet<>(generos).size() != generos.size())
            throw new DadosInvalidosException("Gêneros preferidos não podem se repetir.");
        this.generosPreferidos = new ArrayList<>(generos);
    }

    @Override
    public String perfil() {
        return "Cliente";
    }

    /**
    @Override
    protected Set<Permissao> permissoes() {
        return EnumSet.of(Permissao.COMPRAR_INGRESSOS, Permissao.RECEBER_RECOMENDACOES);
    }

    @Override
    public boolean prefere(Filme filme) {
        return generosPreferidos.contains(filme.getGenero());
    }

    public List<Genero> getGenerosPreferidos() {
        return Collections.unmodifiableList(generosPreferidos);
    }

    @Override
    public String toString() {
        return super.toString() + " | gêneros: " + (generosPreferidos.isEmpty() ? "-" : generosPreferidos);
    }
}
*/