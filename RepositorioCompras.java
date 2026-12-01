import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

public class RepositorioCompras {
    private final Path arquivo;
    private final List<String> historico=new ArrayList<>();
    public RepositorioCompras(String caminho){arquivo=Path.of(caminho);carregar();}
    private void carregar(){
        if(!Files.exists(arquivo))return;
        try{historico.addAll(Files.readAllLines(arquivo));}
        catch(IOException e){throw new UncheckedIOException("Não foi possível carregar histórico de compras.",e);}
    }
    public List<String> listarHistorico(){return Collections.unmodifiableList(historico);}
    public void registrar(Compra compra){
        if(compra.getEstado()!=Compra.Estado.PAGA)throw new IllegalStateException("Somente compras pagas são registradas.");
        String filmes=compra.getIngressos().stream().map(i->i.getFilme().getNome()+"x"+i.getQuantidade()).reduce((a,b)->a+","+b).orElse("-");
        String lanches=compra.getLanches().stream().map(i->i.toString()).reduce((a,b)->a+","+b).orElse("-");
        String linha=LocalDateTime.now()+";"+compra.getComprador().getEmail()+";"+filmes+";"+lanches+";"+compra.getPagamento().descricao()+";"+compra.getTotalPago();
        try{Files.writeString(arquivo,linha+System.lineSeparator(),StandardOpenOption.CREATE,StandardOpenOption.APPEND);historico.add(linha);}
        catch(IOException e){throw new UncheckedIOException("Não foi possível registrar a compra.",e);}
    }
}
