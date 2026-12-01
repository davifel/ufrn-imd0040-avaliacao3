import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Classe abstrata base de todos os usuários.
 * Um mesmo usuário pode ser FUNCIONARIO e CLIENTE.
 */
public abstract class Usuario {
    private static int contador = 1;

    private final int id;
    protected String nome;
    protected String login;
    protected String senha;
    protected boolean ativo;

    private final Set<Papel> papeis = EnumSet.noneOf(Papel.class);
    private final Set<Genero> generosPreferidos = EnumSet.noneOf(Genero.class);

    /** Novo usuário: gera ID automático. */
    protected Usuario(String nome, String login, String senha) {
        this(contador++, nome, login, senha, true);
    }

    /** Restauração a partir do arquivo. */
    protected Usuario(int id, String nome, String login, String senha, boolean ativo) {
        this.id = id;
        contador = Math.max(contador, id + 1);
        setNome(nome);
        setLogin(login);
        setSenha(senha);
        this.ativo = ativo;
    }

    // ---------- Papéis ----------
    public void adicionarPapel(Papel p) {
        if (p == null) throw new IllegalArgumentException("Papel é obrigatório.");
        papeis.add(p);
    }

    public void removerPapel(Papel p) { papeis.remove(p); }

    public boolean temPapel(Papel p) { return papeis.contains(p); }

    public Set<Papel> getPapeis() { return Collections.unmodifiableSet(papeis); }

    // ---------- Permissões ----------
    /** Verifica permissão combinando todos os papéis do usuário. */
    public boolean temPermissao(Permissao p) {
        if (!ativo) return false;
        return switch (p) {
            case GERENCIAR_FILMES, GERENCIAR_SALAS, VENDER_INGRESSOS ->
                    temPapel(Papel.ADMIN) || temPapel(Papel.FUNCIONARIO);
            case GERENCIAR_USUARIOS -> temPapel(Papel.ADMIN);
            case COMPRAR_INGRESSOS, RECEBER_RECOMENDACOES -> temPapel(Papel.CLIENTE);
        };
    }

    // ---------- Preferências (recomendação) ----------
    public void adicionarPreferencia(Genero g) {
        if (g == null) throw new IllegalArgumentException("Gênero é obrigatório.");
        generosPreferidos.add(g);
    }

    public void removerPreferencia(Genero g) { generosPreferidos.remove(g); }

    public Set<Genero> getGenerosPreferidos() {
        return Collections.unmodifiableSet(generosPreferidos);
    }

    // ---------- Setters ----------
    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) throw new IllegalArgumentException("Nome é obrigatório.");
        this.nome = nome.trim();
    }

    public void setLogin(String login) {
        if (login == null || login.isBlank()) throw new IllegalArgumentException("Login é obrigatório.");
        this.login = login.trim();
    }

    public void setSenha(String senha) {
        if (senha == null || senha.length() < 4)
            throw new IllegalArgumentException("Senha deve ter ao menos 4 caracteres.");
        this.senha = senha;
    }

    public void ativar() { this.ativo = true; }
    public void desativar() { this.ativo = false; }

    // ---------- Autenticação ----------
    public boolean autenticar(String login, String senha) {
        return ativo && this.login.equals(login) && this.senha.equals(senha);
    }

    // ---------- Getters ----------
    public int getId() { return id; }
    public String getNome() { return nome; }
    public String getLogin() { return login; }
    public boolean isAtivo() { return ativo; }

    /** Cada subclasse informa o tipo principal (usado no arquivo). */
    public abstract String getTipo();

    @Override
    public String toString() {
        return String.format("[Usuário #%d | %s | login: %s | %s | %s]",
                id, nome, login, papeis.isEmpty() ? "sem papel" : papeis,
                ativo ? "ativo" : "inativo");
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Usuario u && u.id == this.id;
    }

    @Override
    public int hashCode() { return Objects.hash(id); }
}