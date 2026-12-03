package cinema.dominio;

import cinema.enums.Genero;
import cinema.enums.Permissao;
import cinema.enums.TipoUsuario;
import cinema.excecoes.AcessoNegadoException;
import cinema.excecoes.DadosInvalidosException;

import java.util.*;

/**
 * Usuário do sistema. Classe abstrata — polimorfismo de autorização:
 * cada perfil (Cliente, Admin) define o próprio conjunto de permissões e
 * a própria forma de "preferir" um filme para recomendações.
 */
public class Usuario {
    private final String nome;
    private final String email;
    private final Credencial credencial;
    private final TipoUsuario tipo;
    private String codigoAdmin;

    public static final int MAX_GENEROS = 2;

    private final List<Genero> generosPreferidos;

    public Usuario(String nome, String email, Credencial credencial, TipoUsuario tipo, List<Genero> generos){
        if (nome == null || nome.isBlank())
            throw new DadosInvalidosException("Nome é obrigatório.");
        if (email == null || !email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))
            throw new DadosInvalidosException("E-mail inválido: " + email);
        if (credencial == null)
            throw new DadosInvalidosException("Credencial é obrigatória.");
        if (tipo == null)
            throw new DadosInvalidosException("Tipo é obrigatório.");
        this.nome = nome.trim();
        this.email = email.trim().toLowerCase();
        this.credencial = credencial;
        this.tipo = tipo;

        if (generos == null)
            generos = List.of();
        if (generos.size() > MAX_GENEROS)
            throw new DadosInvalidosException("Escolha no máximo " + MAX_GENEROS + " gêneros preferidos.");
        if (new HashSet<>(generos).size() != generos.size())
            throw new DadosInvalidosException("Gêneros preferidos não podem se repetir.");
        this.generosPreferidos = new ArrayList<>(generos);

        this.codigoAdmin = null;
    }

    public Usuario(String nome, String email, Credencial credencial, TipoUsuario tipo, List<Genero> generos, String codigoAdmin){
        this(nome, email, credencial, tipo, generos);

        if ((codigoAdmin == null || codigoAdmin.isBlank()) && tipo == TipoUsuario.ADMIN)
            throw new DadosInvalidosException("Código administrativo obrigatório.");
        this.codigoAdmin = codigoAdmin.trim();
    }

    /** Nome do perfil (ex.: "Cliente"). */
    public String perfil(){
        return tipo.toString();
    }

    /** Permissões do perfil — cada subclasse define as suas. */
    public Set<Permissao> permissoes(){
        if(tipo == TipoUsuario.CLIENTE){
            return EnumSet.of(Permissao.COMPRAR_INGRESSOS, Permissao.RECEBER_RECOMENDACOES);
        }
        if(tipo == TipoUsuario.ADMIN) {
            Set<Permissao> p = EnumSet.allOf(Permissao.class);
            /** p.remove(Permissao.RECEBER_RECOMENDACOES); */
            return p;
        }

        return null; /** Caso de erro */
    }

    /** Se o usuário tem interesse no filme (base das recomendações). */
    public boolean prefere(Filme filme){
        if(tipo == TipoUsuario.CLIENTE){
            return generosPreferidos.contains(filme.getGenero());
        }
        if(tipo == TipoUsuario.ADMIN){
            return false;
        }

        return false; /** Caso de erro */
    }


    /** Partes anteriormente normais */
    public boolean autenticar(String senha) {
        return credencial.confere(senha);
    }

    public boolean possui(Permissao permissao) {
        return permissoes().contains(permissao);
    }

    /** Autorização: lança AcessoNegadoException se o perfil não tem a permissão. */
    public void exigir(Permissao permissao) {
        if (!possui(permissao))
            throw new AcessoNegadoException("Acesso negado: o perfil " + perfil()
                    + " não tem a permissão " + permissao + ".");
    }

    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public Credencial getCredencial() { return credencial; }

    /** Anteriormente só de cliente */
    public List<Genero> getGenerosPreferidos() {
        return Collections.unmodifiableList(generosPreferidos);
    }

    /** Anteriormente só de admin */
    public String getCodigoAdmin() {
        if(tipo == TipoUsuario.ADMIN) {
            return codigoAdmin;
        }

        return null; /** Situação de erro */
    }

    @Override
    public String toString() {
        return "[" + perfil() + "] " + nome + " <" + email + ">";
    }
}
