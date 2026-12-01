import java.io.*;import java.nio.file.*;import java.util.*;
public class Autenticacao {
    private final Map<String,Usuario> usuarios=new LinkedHashMap<>(); private final Path arquivo;
    public Autenticacao(String caminho){
        arquivo=Path.of(caminho);
        usuarios.put("admin@cinema.com",new Admin("Administrador","admin@cinema.com","admin123","ROOT-2026"));
        carregar();
    }
    private void carregar(){
        if(!Files.exists(arquivo))return;
        try{for(String l:Files.readAllLines(arquivo)){String[] p=l.split(";",-1);if(p.length>=4){List<Genero> gs=new ArrayList<>();if(!p[3].isBlank())for(String g:p[3].split(","))gs.add(Genero.valueOf(g));Cliente c=new Cliente(p[0],p[1],p[2],gs);Senhas.registrar(c.getEmail(),p[2]);usuarios.put(p[1],c);}}}
        catch(Exception e){throw new IllegalStateException("Não foi possível carregar usuários: "+e.getMessage(),e);}
    }
    public Cliente cadastrar(String nome,String email,String senha,List<Genero> gs){
        if(usuarios.containsKey(email.toLowerCase()))throw new IllegalArgumentException("E-mail já cadastrado.");
        Cliente c=new Cliente(nome,email,senha,gs);Senhas.registrar(c.getEmail(),senha);usuarios.put(c.getEmail(),c);salvar();return c;
    }
    public Usuario login(String email,String senha){Usuario u=usuarios.get(email.toLowerCase());if(u==null||!u.autenticar(email,senha))throw new SecurityException("E-mail ou senha incorretos.");return u;}
    private void salvar(){try{List<String> ls=new ArrayList<>();for(Usuario u:usuarios.values())if(u instanceof Cliente && !(u instanceof Admin)){Cliente c=(Cliente)u;ls.add(c.getNome()+";"+c.getEmail()+";"+senhaParaPersistencia(c)+";"+String.join(",",c.getGenerosPreferidos().stream().map(Enum::name).toList()));}Files.write(arquivo,ls);}catch(IOException e){throw new UncheckedIOException(e);}}
    // Mantido simples para atividade acadêmica; em produção, armazenar hash com salt.
    private String senhaParaPersistencia(Cliente c){return Senhas.obter(c);}
}
