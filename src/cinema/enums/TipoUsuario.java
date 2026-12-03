package cinema.enums;

public enum TipoUsuario {
    CLIENTE("Cliente"),
    ADMIN("Admin");

    private final String nome;

    TipoUsuario(String n){
        this.nome = n;
    }

    @Override
    public String toString() {
        return nome;
    }
}
