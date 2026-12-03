/**package cinema.dominio;

import cinema.enums.Permissao;
import cinema.excecoes.DadosInvalidosException;

import java.util.EnumSet;
import java.util.Set;

/**
 * Administrador: gerencia filmes, sessões, lanchonete e relatórios.
 * Também pode comprar, mas não recebe recomendações (não tem gêneros favoritos).

public class Admin extends Usuario {
    private final String codigoAdmin;

    public Admin(String nome, String email, Credencial credencial, String codigoAdmin) {
        super(nome, email, credencial);
        if (codigoAdmin == null || codigoAdmin.isBlank())
            throw new DadosInvalidosException("Código administrativo obrigatório.");
        this.codigoAdmin = codigoAdmin.trim();
    }

    @Override
    public String perfil() {
        return "Admin";
    }

    /**
    @Override
    protected Set<Permissao> permissoes() {
        Set<Permissao> p = EnumSet.allOf(Permissao.class);
        p.remove(Permissao.RECEBER_RECOMENDACOES);
        return p;
    }


    @Override
    public boolean prefere(Filme filme) {
        return false;
    }

    public String getCodigoAdmin() {
        return codigoAdmin;
    }
}
*/