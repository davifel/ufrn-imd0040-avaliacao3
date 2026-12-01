
import java.io.UncheckedIOException;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;

public class Main {
    private static final Scanner in=new Scanner(System.in);
    private static Bilheteria bilheteria;
    private static Autenticacao autenticacao;
    private static final Lanchonete lanchonete=new Lanchonete();
    private static final RepositorioCompras repositorioCompras=new RepositorioCompras("compras.txt");

    public static void main(String[] args){
        try{
            bilheteria=new Bilheteria("bilheteria.txt"); autenticacao=new Autenticacao("usuarios.txt");
            if(bilheteria.listarTodos().isEmpty()) carregarExemplos();
            System.out.println("=== CINEMA POO ===");
            while(true){
                System.out.println("\n1 - Cadastrar cliente\n2 - Login\n0 - Sair");
                int op=lerInt("Opção: ");
                try{
                    if(op==1)cadastrar();
                    else if(op==2){Usuario u=autenticacao.login(lerTexto("E-mail: "),lerTexto("Senha: "));System.out.println("Bem-vindo(a), "+u.getNome()+"!");menuUsuario(u);}
                    else if(op==0)break; else System.out.println("Opção inválida.");
                }catch(RuntimeException e){System.out.println("Erro: "+e.getMessage());}
            }
            System.out.println("Até logo!");
        }catch(UncheckedIOException|IllegalStateException e){System.out.println("Falha ao iniciar: "+e.getMessage());}
    }
    private static void cadastrar(){
        String nome=lerTexto("Nome: "),email=lerTexto("E-mail: "),senha=lerTexto("Senha (mín. 4): ");
        List<Genero> gs=new ArrayList<>();
        System.out.println("Escolha até dois gêneros preferidos (0 para terminar):");
        while(gs.size()<2){Genero g=lerGeneroOpcional();if(g==null)break;if(gs.contains(g))System.out.println("Gênero já selecionado.");else gs.add(g);}
        Cliente c=autenticacao.cadastrar(nome,email,senha,gs);System.out.println("Cadastro realizado para "+c.getNome()+". Faça login.");
    }
    private static void menuUsuario(Usuario u){
        boolean sair=false;
        while(!sair){
            System.out.println("\n=== MENU ===\n1 - Comprar ingresso\n2 - Ver filmes em cartaz\n3 - Ver meus gêneros recomendados\n4 - Comprar lanche avulso\n5 - Listar lanches e combos"+(u.isAdmin()?"\n6 - Administração":"")+"\n0 - Logout");
            int op=lerInt("Opção: ");
            try{
                switch(op){
                    case 1 -> comprar(u);
                    case 2 -> imprimir(bilheteria.listarEmCartaz());
                    case 3 -> {if(u instanceof Cliente c)imprimir(bilheteria.recomendarPara(c));}
                    case 4 -> comprarLanche(u);
                    case 5 -> listarLanchonete();
                    case 6 -> {u.exigirAdmin();menuAdmin();}
                    case 0 -> sair=true;
                    default -> System.out.println("Opção inválida.");
                }
            }catch(RuntimeException e){System.out.println("Erro: "+e.getMessage());}
        }
    }
    private static void comprar(Usuario u){
        List<Filme> filmes=bilheteria.listarEmCartaz();if(filmes.isEmpty()){System.out.println("Sem filmes em cartaz.");return;}
        imprimir(filmes);int id=lerInt("ID do filme: ");Filme f=bilheteria.consultarPorId(id);
        if(f==null||f.getStatus()!=StsFilme.EXIBICAO)throw new IllegalArgumentException("Filme indisponível.");
        if(f.getClassificacao()>18)System.out.println("Atenção: classificação indicativa de "+f.getClassificacao()+" anos.");
        if(f.getSalas().isEmpty())throw new IllegalStateException("Filme sem sessões.");
        f.getSalas().forEach(System.out::println);
        int sid=lerInt("ID da sessão/sala: ");Sala sala=f.buscarSala(sid);
        if(sala==null)throw new IllegalArgumentException("Sessão não encontrada.");
        int qtd=lerInt("Quantidade de ingressos: ");
        if(qtd<=0)throw new IllegalArgumentException("Quantidade deve ser positiva.");
        if(qtd>sala.getLugares())throw new IllegalStateException("Lugares insuficientes.");
        Compra compra=new Compra(u);
        double unitario=precoIngresso(sala);
        if(!bilheteria.venderIngressos(id,sid,qtd))throw new IllegalStateException("Lugares insuficientes.");
        compra.adicionarIngresso(new Ingresso(f,sala,qtd,unitario));
        System.out.printf("Subtotal dos ingressos: R$ %.2f%n",compra.subtotal());
        // Oferta esporádica: sessões D-BOX ou VIP e chance fixa de 1 em 2.
        if((sala instanceof SalaDBOX || sala instanceof SalaVIP) && new Random().nextBoolean()){
            List<Combo> ativos=lanchonete.listarCombosAtivos();
            if(!ativos.isEmpty()&&lerBool("Oferta especial de ingresso + combo com 10%% de desconto. Deseja? (s/n): ")){
                Combo c=ativos.get(0);System.out.println(c);
                compra.adicionarLanche(c.getPipoca());compra.adicionarLanche(c.getRefrigerante());
                compra.aplicarDescontoCombo(c.getPipoca().getPreco()+c.getRefrigerante().getPreco()-c.getPreco());
                // ajuste adicional de 10% no conjunto de ingresso e combo
                compra.aplicarDescontoCombo((qtd*unitario+c.getPreco())*0.10);
            }
        }
        if(lerBool("Deseja adicionar lanches? (s/n): ")) adicionarLanches(compra);
        finalizar(compra);
    }
    private static double precoIngresso(Sala s){double p=20;if(s instanceof SalaVIP)p+=15;else if(s instanceof SalaDBOX)p+=10;if(s.isTrid())p+=5;return p;}
    private static void comprarLanche(Usuario u){Compra c=new Compra(u);adicionarLanches(c);if(c.getLanches().isEmpty())return;System.out.printf("Total: R$ %.2f%n",c.totalBase());finalizar(c);}
    private static void adicionarLanches(Compra c){
        listarLanchonete();
        while(true){
            int prod=lerInt("Produto (1-pipoca, 2-refrigerante, 0-finalizar): ");if(prod==0)break;
            if(prod<1||prod>2)throw new IllegalArgumentException("Produto inválido.");
            ItemLanchonete.Tamanho tam=lerTamanho();
            ItemLanchonete.Produto p=prod==1?ItemLanchonete.Produto.PIPOCA:ItemLanchonete.Produto.REFRIGERANTE;
            c.adicionarLanche(lanchonete.buscar(p,tam));
        }
    }
    private static void finalizar(Compra c){
        if(c.getIngressos().isEmpty())throw new IllegalStateException("Compra sem ingresso.");
        System.out.printf("Total antes do pagamento: R$ %.2f%n",c.totalBase());
        c.aguardarPagamento();
        System.out.println("Pagamento: 1-à vista (10% desconto), 2-cartão");
        int op=lerInt("Opção: ");Pagamento pg=op==1?new PagamentoAVista(c.totalBase()):new PagamentoCartao(c.totalBase(),lerInt("Parcelas (1 a 6): "));
        double total=c.pagar(pg);
        repositorioCompras.registrar(c);
        System.out.println("Compra concluída! "+pg.descricao()+" | Total pago: R$ "+String.format("%.2f",total));
    }
    private static void listarLanchonete(){System.out.println("-- Produtos --");lanchonete.listar().forEach(System.out::println);System.out.println("-- Combos ativos --");lanchonete.listarCombosAtivos().forEach(System.out::println);}
    private static void menuAdmin(){
        boolean sair=false;
        while(!sair){
            System.out.println("\n=== ADMINISTRAÇÃO ===\n1-Cadastrar filme\n2-Alterar filme\n3-Remover filme\n4-Adicionar sessão\n5-Remover sessão\n6-Alterar preço de lanche\n7-Redefinir promoção de combo\n8-Cadastrar combo\n9-Remover combo\n10-Listar todos os filmes\n11-Histórico de compras\n0-Voltar");
            int op=lerInt("Opção: ");
            try{
                switch(op){
                    case 1 -> cadastrarFilme();
                    case 2 -> alterarFilme();
                    case 3 -> System.out.println(bilheteria.removerFilme(lerInt("ID: "))?"Removido.":"Não encontrado.");
                    case 4 -> adicionarSala();
                    case 5 -> System.out.println(bilheteria.removerSala(lerInt("ID filme: "),lerInt("ID sessão: "))?"Sessão removida.":"Não encontrada.");
                    case 6 -> {ItemLanchonete.Produto p=lerProduto();ItemLanchonete.Tamanho t=lerTamanho();lanchonete.alterarPreco(p,t,lerDouble("Novo preço: "));System.out.println("Preço alterado.");}
                    case 7 -> {listarCombosAdmin();int i=lerInt("Índice do combo: ");double v=lerDouble("Novo preço: ");LocalDate a=LocalDate.parse(lerTexto("Início (AAAA-MM-DD): "));LocalDate b=LocalDate.parse(lerTexto("Fim (AAAA-MM-DD): "));lanchonete.redefinirCombo(i,v,a,b);}
                    case 9 -> {listarCombosAdmin();lanchonete.removerCombo(lerInt("Índice do combo: "));}
                    case 10 -> imprimir(bilheteria.listarTodos());
                    case 11 -> repositorioCompras.listarHistorico().forEach(System.out::println);
                    case 8 -> {ItemLanchonete p=lanchonete.buscar(ItemLanchonete.Produto.PIPOCA,lerTamanho());ItemLanchonete r=lanchonete.buscar(ItemLanchonete.Produto.REFRIGERANTE,lerTamanho());lanchonete.adicionarCombo(new Combo(lerTexto("Nome do combo: "),p,r,lerDouble("Preço promocional: "),LocalDate.parse(lerTexto("Início AAAA-MM-DD: ")),LocalDate.parse(lerTexto("Fim AAAA-MM-DD: "))));}
                    case 0 -> sair=true;default -> System.out.println("Opção inválida.");
                }
            }catch(RuntimeException e){System.out.println("Erro administrativo: "+e.getMessage());}
        }
    }
    private static void listarCombosAdmin(){int i=0;for(Combo c:lanchonete.listarTodosCombos())System.out.println((i++)+" - "+c);}
    private static void cadastrarFilme(){Filme f=bilheteria.cadastrarFilme(lerTexto("Nome: "),lerGenero(),lerInt("Classificação: "),lerInt("Duração: "),lerStatus());System.out.println("Filme #"+f.getId()+" cadastrado.");}
    private static void alterarFilme(){int id=lerInt("ID: ");bilheteria.alterarFilme(id,lerTexto("Nome: "),lerGenero(),lerInt("Classificação: "),lerInt("Duração: "),lerStatus());}
    private static void adicionarSala(){int id=lerInt("ID filme: "),tipo=lerInt("1-Normal 2-VIP 3-D-BOX: "),num=lerInt("Número da sala: "),cap=lerInt("Capacidade: ");LocalTime h=LocalTime.parse(lerTexto("Horário HH:mm: "));boolean trid=lerBool("3D? (s/n): ");Sala s=switch(tipo){case 1->new SalaNormal(num,cap,h,trid);case 2->new SalaVIP(num,cap,h,trid,lerBool("Atendimento? (s/n): "));case 3->new SalaDBOX(num,cap,h,trid);default->throw new IllegalArgumentException("Tipo inválido.");};bilheteria.adicionarSala(id,s);}
    private static void carregarExemplos(){Filme a=bilheteria.cadastrarFilme("Velozes e Furiosos",Genero.ACAO,14,130,StsFilme.EXIBICAO);bilheteria.adicionarSala(a.getId(),new SalaNormal(1,120,LocalTime.of(18,0),false));bilheteria.adicionarSala(a.getId(),new SalaDBOX(3,40,LocalTime.of(20,30),true));Filme b=bilheteria.cadastrarFilme("Divertida Mente 2",Genero.ANIMACAO,0,100,StsFilme.EXIBICAO);bilheteria.adicionarSala(b.getId(),new SalaVIP(2,30,LocalTime.of(16,0),true,true));}
    private static void imprimir(List<Filme> fs){if(fs.isEmpty())System.out.println("Nenhum filme encontrado.");fs.forEach(System.out::println);}
    private static String lerTexto(String m){System.out.print(m);return in.nextLine().trim();}
    private static int lerInt(String m){while(true)try{return Integer.parseInt(lerTexto(m));}catch(NumberFormatException e){System.out.println("Digite inteiro.");}}
    private static double lerDouble(String m){while(true)try{return Double.parseDouble(lerTexto(m).replace(',','.'));}catch(NumberFormatException e){System.out.println("Digite valor válido.");}}
    private static boolean lerBool(String m){while(true){String s=lerTexto(m).toLowerCase();if(s.equals("s"))return true;if(s.equals("n"))return false;}}
    private static Genero lerGenero(){Genero[] a=Genero.values();for(int i=0;i<a.length;i++)System.out.println((i+1)+"-"+a[i]);int n=lerInt("Gênero: ");if(n<1||n>a.length)throw new IllegalArgumentException("Gênero inválido.");return a[n-1];}
    private static Genero lerGeneroOpcional(){Genero[] a=Genero.values();for(int i=0;i<a.length;i++)System.out.println((i+1)+"-"+a[i]);int n=lerInt("Gênero (0 encerra): ");if(n==0)return null;if(n<1||n>a.length)throw new IllegalArgumentException("Gênero inválido.");return a[n-1];}
    private static StsFilme lerStatus(){StsFilme[] a=StsFilme.values();for(int i=0;i<a.length;i++)System.out.println((i+1)+"-"+a[i]);int n=lerInt("Status: ");if(n<1||n>a.length)throw new IllegalArgumentException("Status inválido.");return a[n-1];}
    private static ItemLanchonete.Tamanho lerTamanho(){int n=lerInt("Tamanho (1-P, 2-M, 3-G): ");return switch(n){case 1->ItemLanchonete.Tamanho.P;case 2->ItemLanchonete.Tamanho.M;case 3->ItemLanchonete.Tamanho.G;default->throw new IllegalArgumentException("Tamanho inválido.");};}
    private static ItemLanchonete.Produto lerProduto(){int n=lerInt("1-Pipoca 2-Refrigerante: ");return switch(n){case 1->ItemLanchonete.Produto.PIPOCA;case 2->ItemLanchonete.Produto.REFRIGERANTE;default->throw new IllegalArgumentException("Produto inválido.");};}
}
