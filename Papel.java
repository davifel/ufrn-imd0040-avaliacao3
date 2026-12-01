/** Papéis que um usuário pode acumular. */
public enum Papel {
    ADMIN("Administrador"),
    FUNCIONARIO("Funcionário"),
    CLIENTE("Cliente");

    private final String nome;

    Papel(String nome) { this.nome = nome; }

    public String getNome() { return nome; }

    @Override
    public String toString() { return nome; }
}