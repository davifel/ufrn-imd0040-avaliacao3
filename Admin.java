import java.util.List;
public class Admin extends Cliente {
    private final String codigoAdmin;
    public Admin(String nome,String email,String senha,String codigoAdmin){
        super(nome,email,senha,List.of(Genero.ACAO,Genero.FICCAO_CIENTIFICA));
        if(codigoAdmin==null || codigoAdmin.isBlank()) throw new IllegalArgumentException("Código administrativo obrigatório.");
        this.codigoAdmin=codigoAdmin;
    }
    @Override public boolean isAdmin(){return true;}
    public String getCodigoAdmin(){return codigoAdmin;}
}
