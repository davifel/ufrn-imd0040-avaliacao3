import java.util.*;
public class Cliente extends Usuario {
    private final List<Genero> generosPreferidos;
    public Cliente(String nome,String email,String senha,List<Genero> preferencias){
        super(nome,email,senha);
        if(preferencias==null || preferencias.size()>2 || new HashSet<>(preferencias).size()!=preferencias.size())
            throw new IllegalArgumentException("Informe até dois gêneros preferidos, sem repetição.");
        this.generosPreferidos=new ArrayList<>(preferencias);
    }
    public List<Genero> getGenerosPreferidos(){return Collections.unmodifiableList(generosPreferidos);}
    public boolean prefere(Filme f){return generosPreferidos.contains(f.getGenero());}
}
