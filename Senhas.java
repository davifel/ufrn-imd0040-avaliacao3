import java.util.*;
/** Cofre em memória usado somente para serializar cadastro nesta versão didática. */
public final class Senhas {
    private static final Map<String,String> dados=new HashMap<>();
    private Senhas(){}
    public static void registrar(String email,String senha){dados.put(email.toLowerCase(),senha);}
    public static String obter(Cliente c){return dados.getOrDefault(c.getEmail(),"");}
}
