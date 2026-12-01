import java.time.LocalDate;
import java.util.*;
import java.io.*;
import java.nio.file.*;

public class Lanchonete {
    private final Map<String,ItemLanchonete> itens=new LinkedHashMap<>();
    private final List<Combo> combos=new ArrayList<>();
    private final Path arquivo;

    public Lanchonete(){ this("lanchonete.txt"); }
    public Lanchonete(String caminho){
        arquivo=Path.of(caminho);
        for(ItemLanchonete.Produto p:ItemLanchonete.Produto.values())
            for(ItemLanchonete.Tamanho t:ItemLanchonete.Tamanho.values()){
                double base=p==ItemLanchonete.Produto.PIPOCA?10:7;
                double fator=switch(t){case P->1;case M->1.5;case G->2;};
                itens.put(chave(p,t),new ItemLanchonete(p,t,base*fator));
            }
        combos.add(new Combo("Combo Clássico",buscar(ItemLanchonete.Produto.PIPOCA,ItemLanchonete.Tamanho.M),
            buscar(ItemLanchonete.Produto.REFRIGERANTE,ItemLanchonete.Tamanho.M),22,LocalDate.now().minusDays(1),LocalDate.now().plusDays(30)));
        carregar();
    }
    private String chave(ItemLanchonete.Produto p,ItemLanchonete.Tamanho t){return p+"-"+t;}
    public ItemLanchonete buscar(ItemLanchonete.Produto p,ItemLanchonete.Tamanho t){return itens.get(chave(p,t));}
    public List<ItemLanchonete> listar(){return new ArrayList<>(itens.values());}
    public List<Combo> listarCombosAtivos(){return combos.stream().filter(c->c.estaAtivo(LocalDate.now())).toList();}
    public void alterarPreco(ItemLanchonete.Produto p,ItemLanchonete.Tamanho t,double preco){buscar(p,t).setPreco(preco);salvar();}
    public void adicionarCombo(Combo c){combos.add(c);salvar();}
    public void removerCombo(int indice){if(indice<0||indice>=combos.size())throw new IllegalArgumentException("Combo inexistente.");combos.remove(indice);salvar();}
    public void redefinirCombo(int indice,double preco,LocalDate ini,LocalDate fim){if(indice<0||indice>=combos.size())throw new IllegalArgumentException("Combo inexistente.");combos.get(indice).redefinirPromocao(preco,ini,fim);salvar();}
    public List<Combo> listarTodosCombos(){return Collections.unmodifiableList(combos);}
    private void carregar(){
        if(!Files.exists(arquivo))return;
        try{for(String linha:Files.readAllLines(arquivo)){
            String[] c=linha.split(";",-1);
            if(c[0].equals("P")) buscar(ItemLanchonete.Produto.valueOf(c[1]),ItemLanchonete.Tamanho.valueOf(c[2])).setPreco(Double.parseDouble(c[3]));
            else if(c[0].equals("C")) combos.add(new Combo(c[1],buscar(ItemLanchonete.Produto.PIPOCA,ItemLanchonete.Tamanho.valueOf(c[2])),buscar(ItemLanchonete.Produto.REFRIGERANTE,ItemLanchonete.Tamanho.valueOf(c[3])),Double.parseDouble(c[4]),LocalDate.parse(c[5]),LocalDate.parse(c[6])));
        }}catch(Exception e){throw new IllegalStateException("Arquivo da lanchonete inválido: "+e.getMessage(),e);}
    }
    private void salvar(){
        try{List<String> linhas=new ArrayList<>();
            for(ItemLanchonete i:itens.values())linhas.add("P;"+i.getProduto()+";"+i.getTamanho()+";"+i.getPreco());
            for(Combo c:combos)linhas.add("C;"+c.getNome().replace(";","")+ ";"+c.getPipoca().getTamanho()+";"+c.getRefrigerante().getTamanho()+";"+c.getPreco()+";"+c.getInicio()+";"+c.getFim());
            Files.write(arquivo,linhas);
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
}
