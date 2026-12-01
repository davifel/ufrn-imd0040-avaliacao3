public class Usuario {
    private final String nome, email, senha;
    public Usuario(String nome, String email, String senha) {
        if (nome == null || nome.isBlank() || email == null || !email.contains("@") || senha == null || senha.length() < 4)
            throw new IllegalArgumentException("Nome, e-mail válido e senha com ao menos 4 caracteres são obrigatórios.");
        this.nome=nome.trim(); this.email=email.trim().toLowerCase(); this.senha=senha;
    }
    public String getNome(){return nome;} public String getEmail(){return email;}
    public boolean autenticar(String email, String senha){return this.email.equalsIgnoreCase(email) && this.senha.equals(senha);}
    public boolean isAdmin(){return false;}
    public void exigirAdmin(){if(!isAdmin()) throw new SecurityException("Operação permitida somente para administrador.");}
}
