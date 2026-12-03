package cinema.ui;

import cinema.dominio.*;
import cinema.enums.FormaPagamento;
import cinema.enums.Genero;
import cinema.enums.TipoSala;
import cinema.enums.Permissao;
import cinema.enums.Produto;
import cinema.enums.StatusFilme;
import cinema.enums.Tamanho;
import cinema.excecoes.CinemaException;
import cinema.excecoes.DadosInvalidosException;
import cinema.excecoes.OperacaoNaoPermitidaException;
import cinema.persistencia.Repositorio;
import cinema.servico.Cinema;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Laço de menus da aplicação (interação via terminal). Erros de regra de
 * negócio sobem como {@link CinemaException} e são tratados num único ponto
 * ({@link #executar(Acao)}), que também salva os dados após cada ação.
 */
public class Aplicacao {
    @FunctionalInterface
    private interface Acao {
        void rodar();
    }

    private final Cinema cinema;
    private final Repositorio repo;
    private final Console console;
    private Usuario usuario; // usuário logado

    public Aplicacao(Cinema cinema, Repositorio repo, Console console) {
        this.cinema = cinema;
        this.repo = repo;
        this.console = console;
    }

    public void iniciar() {
        console.escrever("=== CINEMA POO ===");
        while (true) {
            console.escrever("\n1) Cadastrar cliente   2) Login   0) Sair");
            String op = console.linha("Opção");
            switch (op) {
                case "1" -> executar(this::cadastrarCliente);
                case "2" -> executar(this::login);
                case "0" -> {
                    repo.salvar(cinema);
                    console.escrever("Dados salvos. Até logo!");
                    return;
                }
                default -> console.escrever("Opção inválida.");
            }
            if (usuario != null)
                menuUsuario();
        }
    }

    // =====================================================================
    // Utilitários
    // =====================================================================

    /** Roda uma ação tratando erros de negócio e salvando ao final. */
    private void executar(Acao acao) {
        try {
            acao.rodar();
            repo.salvar(cinema);
        } catch (CinemaException e) {
            console.escrever("[erro] " + e.getMessage());
        }
    }

    private List<Genero> lerGeneros() {
        List<Genero> gs = new ArrayList<>();
        console.escrever("Escolha até 2 gêneros preferidos (0 encerra):");
        Genero[] todos = Genero.values();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < todos.length; i++)
            sb.append(i + 1).append(") ").append(todos[i]).append(i % 4 == 3 ? "\n" : "   ");
        console.escrever(sb.toString().stripTrailing());
        while (gs.size() < 2) {
            int n = console.inteiro("Gênero", 0, todos.length);
            if (n == 0)
                break;
            gs.add(todos[n - 1]); // repetição é barrada pela regra em Cliente
        }
        return gs;
    }

    // =====================================================================
    // Acesso
    // =====================================================================

    private void cadastrarCliente() {
        String nome = console.texto("Nome");
        String email = console.texto("E-mail");
        String senha = console.texto("Senha (mín. 4)");
        List<Genero> gs = lerGeneros();
        var c = cinema.cadastrarCliente(nome, email, senha, gs);
        console.escrever("Cliente cadastrado: " + c);
    }

    private void login() {
        usuario = cinema.login(console.texto("E-mail"), console.texto("Senha"));
        console.escrever("Bem-vindo(a), " + usuario.getNome() + "! Perfil: " + usuario.perfil());
    }

    // =====================================================================
    // Menu do usuário logado
    // =====================================================================

    private void menuUsuario() {
        while (usuario != null) {
            StringBuilder m = new StringBuilder("\n=== MENU (" + usuario.perfil() + ") ===\n"
                    + "1) Filmes em cartaz      2) Buscar filme por título\n"
                    + "3) Recomendados p/ mim   4) Comprar ingressos\n"
                    + "5) Comprar lanche avulso 6) Cardápio e combos\n"
                    + "7) Minhas compras        8) Estornar compra");
            if (usuario.possui(Permissao.GERENCIAR_FILMES))
                m.append("\n9) Administração");
            m.append("\n0) Logout");
            console.escrever(m);
            String op = console.linha("Opção");
            switch (op) {
                case "1" -> console.listar(cinema.listarEmCartaz(), "Nenhum filme em cartaz.");
                case "2" -> executar(() -> console.listar(
                        cinema.buscarPorTitulo(console.texto("Trecho do título")), "Nenhum filme encontrado."));
                case "3" -> executar(() -> console.listar(
                        cinema.recomendarPara(usuario), "Nenhum filme em cartaz dos seus gêneros."));
                case "4" -> executar(this::comprarIngressos);
                case "5" -> executar(this::comprarLancheAvulso);
                case "6" -> mostrarCardapio();
                case "7" -> console.listar(cinema.comprasDe(usuario), "Você ainda não tem compras.");
                case "8" -> executar(this::estornar);
                case "9" -> executar(() -> {
                    usuario.exigir(Permissao.GERENCIAR_FILMES); // autorização
                    menuAdmin();
                });
                case "0" -> {
                    console.escrever("Logout de " + usuario.getNome() + ".");
                    usuario = null;
                }
                default -> console.escrever("Opção inválida.");
            }
        }
    }

    // --- compras ---

    private void comprarIngressos() {
        List<Filme> emCartaz = cinema.listarEmCartaz();
        if (emCartaz.isEmpty())
            throw new OperacaoNaoPermitidaException("Nenhum filme em cartaz.");
        console.listar(emCartaz, "");
        Filme f = cinema.buscarFilme(console.inteiro("ID do filme"));
        f.exigirVendaPermitida();
        if (f.getSessoes().isEmpty())
            throw new OperacaoNaoPermitidaException("\"" + f.getTitulo() + "\" não tem sessões.");
        if (f.getClassificacao() >= 16)
            console.escrever("Atenção: classificação " + f.getClassificacao()
                    + " anos — documento poderá ser exigido na entrada.");
        Compra compra = cinema.iniciarCompra(usuario);
        try {
            int idSala = console.inteiro("ID da sessão");
            int qtd = console.inteiro("Quantidade de ingressos");
            Ingresso ing = cinema.adicionarIngressos(compra, f.getId(), idSala, qtd);
            console.escrever(String.format("Reservado: %s (R$ %.2f cada)", ing, ing.getPrecoUnitario()));
            if (ing.getSala().getTipo() == TipoSala.VIP)
                console.escrever(ing.getSala().atendimento());

            Optional<Combo> oferta = cinema.ofertaCombo(compra, ing.getSala());
            if (oferta.isPresent()) {
                Combo combo = oferta.get();
                console.escrever("*** OFERTA: " + combo + " + 10% de desconto em ingressos e combo! ***");
                if (console.confirmar("Aceita a oferta?")) {
                    double d = cinema.aplicarOfertaCombo(compra, combo, ing);
                    console.escrever(String.format("Oferta aplicada: desconto de R$ %.2f.", d));
                }
            }
            if (console.confirmar("Deseja adicionar lanches?"))
                adicionarLanches(compra);
            concluirPagamento(compra);
        } catch (RuntimeException e) {
            desfazerSePendente(compra);
            throw e;
        }
    }

    private void comprarLancheAvulso() {
        Compra compra = cinema.iniciarCompra(usuario);
        try {
            adicionarLanches(compra);
            if (compra.getLanches().isEmpty()) {
                cinema.cancelarCompra(compra);
                console.escrever("Nenhum lanche escolhido.");
                return;
            }
            concluirPagamento(compra);
        } catch (RuntimeException e) {
            desfazerSePendente(compra);
            throw e;
        }
    }

    private void desfazerSePendente(Compra compra) {
        if (compra.emAberto()) {
            cinema.cancelarCompra(compra);
            console.escrever("Compra #" + compra.getId() + " cancelada; assentos liberados.");
        }
    }

    private void adicionarLanches(Compra compra) {
        mostrarCardapio();
        while (true) {
            int p = console.inteiro("Produto (1-pipoca, 2-refrigerante, 3-Combo, 0-finalizar)", 0, 3);
            if (p == 0)
                return;

            Produto produto;
            switch(p){
                case 1: {
                    produto = Produto.PIPOCA;
                    Tamanho t = console.escolher("Tamanho", Tamanho.values());
                    cinema.adicionarLanche(compra, produto, t);
                }
                break;
                case 2: {
                    produto = Produto.REFRIGERANTE;
                    Tamanho t = console.escolher("Tamanho", Tamanho.values());
                    cinema.adicionarLanche(compra, produto, t);
                }
                break;
                case 3: {
                    int idCombo = console.inteiro("ID do Combo");

                    double v = cinema.adicionarCombo(compra, cinema.getLanchonete().buscarCombo(idCombo - 1));
                }
                break;
            }

            console.escrever(String.format("Adicionado. Subtotal: R$ %.2f", compra.totalBase()));

            /**
            Produto produto = p == 1 ? Produto.PIPOCA : Produto.REFRIGERANTE;
            Tamanho t = console.escolher("Tamanho", Tamanho.values());
            cinema.adicionarLanche(compra, produto, t);
            console.escrever(String.format("Adicionado. Subtotal: R$ %.2f", compra.totalBase()));
            */

        }
    }

    private void concluirPagamento(Compra compra) {
        cinema.fecharCompra(compra);
        console.escrever("\n--- Resumo ---");
        console.escrever(compra);
        FormaPagamento forma = console.escolher("Forma de pagamento", FormaPagamento.values());
        Pagamento pg = forma == FormaPagamento.A_VISTA
                ? new PagamentoAVista(compra.totalBase())
                : new PagamentoCartao(compra.totalBase(), console.inteiro("Parcelas (1 a 6)"));
        console.escrever(String.format("%s → total a pagar: R$ %.2f", pg.descricao(), pg.calcularTotal()));
        if (!console.confirmar("Confirmar pagamento?")) {
            cinema.cancelarCompra(compra);
            console.escrever("Compra cancelada pelo cliente; assentos liberados.");
            return;
        }
        double total = cinema.pagarCompra(compra, pg);
        console.escrever(String.format("Compra #%d concluída! Total pago: R$ %.2f", compra.getId(), total));
    }

    private void estornar() {
        console.listar(cinema.comprasDe(usuario), "Você não tem compras.");
        Compra c = cinema.estornarCompra(usuario, console.inteiro("ID da compra"));
        console.escrever(String.format("Compra #%d estornada (R$ %.2f devolvidos). Assentos liberados.",
                c.getId(), c.getTotalPago()));
    }

    private void mostrarCardapio() {
        console.escrever("-- Lanchonete --");
        console.listar(cinema.getLanchonete().listarItens(), "(vazio)");
        console.escrever("-- Combos vigentes --");
        console.listar(cinema.getLanchonete().combosAtivos(cinema.hoje()), "(nenhum)");
    }

    // =====================================================================
    // Administração
    // =====================================================================

    private void menuAdmin() {
        while (true) {
            console.escrever("\n=== ADMINISTRAÇÃO ===\n"
                    + " 1) Cadastrar filme      2) Listar todos os filmes  3) Alterar filme\n"
                    + " 4) Alterar status       5) Remover filme           6) Adicionar sessão\n"
                    + " 7) Remover sessão       8) Alterar preço de lanche 9) Cadastrar combo\n"
                    + "10) Redefinir combo     11) Remover combo          12) Histórico de compras\n"
                    + "13) Relatório de ocupação e faturamento\n"
                    + " 0) Voltar");
            String op = console.linha("Opção");
            switch (op) {
                case "1" -> executar(this::cadastrarFilme);
                case "2" -> console.listar(cinema.listarFilmes(), "Nenhum filme cadastrado.");
                case "3" -> executar(this::alterarFilme);
                case "4" -> executar(() -> {
                    int id = console.inteiro("ID do filme");
                    cinema.alterarStatusFilme(usuario, id, console.escolher("Novo status", StatusFilme.values()));
                    console.escrever(cinema.buscarFilme(id));
                });
                case "5" -> executar(() -> {
                    cinema.removerFilme(usuario, console.inteiro("ID do filme"));
                    console.escrever("Filme removido.");
                });
                case "6" -> executar(this::adicionarSessao);
                case "7" -> executar(() -> {
                    cinema.removerSessao(usuario, console.inteiro("ID do filme"), console.inteiro("ID da sessão"));
                    console.escrever("Sessão removida.");
                });
                case "8" -> executar(() -> {
                    Produto p = console.escolher("Produto", Produto.values());
                    Tamanho t = console.escolher("Tamanho", Tamanho.values());
                    cinema.alterarPrecoLanche(usuario, p, t, console.decimal("Novo preço"));
                    console.escrever("Preço alterado: " + cinema.getLanchonete().buscar(p, t));
                });
                case "9" -> executar(this::cadastrarCombo);
                case "10" -> executar(() -> {
                    listarCombosComIndice();
                    cinema.redefinirCombo(usuario, console.inteiro("Índice do combo"),
                            console.decimal("Novo preço"), console.data("Início"), console.data("Fim"));
                    console.escrever("Promoção redefinida.");
                });
                case "11" -> executar(() -> {
                    listarCombosComIndice();
                    cinema.removerCombo(usuario, console.inteiro("Índice do combo"));
                    console.escrever("Combo removido.");
                });
                case "12" -> executar(() -> console.listar(cinema.historico(usuario), "Nenhuma compra registrada."));
                case "13" -> executar(() -> {
                    console.escrever("-- Ocupação das sessões --");
                    console.listar(cinema.relatorioOcupacao(usuario), "(sem sessões)");
                    console.escrever(String.format("Faturamento (compras pagas): R$ %.2f", cinema.faturamento(usuario)));
                });
                case "0" -> {
                    return;
                }
                default -> console.escrever("Opção inválida.");
            }
        }
    }

    private void cadastrarFilme() {
        String titulo = console.texto("Título");
        Genero g = console.escolher("Gênero", Genero.values());
        int classificacao = console.inteiro("Classificação indicativa (0 = livre)");
        int duracao = console.inteiro("Duração (min)");
        StatusFilme st = console.escolher("Status", StatusFilme.values());
        Filme f = cinema.cadastrarFilme(usuario, titulo, g, classificacao, duracao, st);
        console.escrever("Filme cadastrado: " + f);
    }

    private void alterarFilme() {
        Filme f = cinema.buscarFilme(console.inteiro("ID do filme"));
        console.escrever(f);
        String titulo = console.linha("Título [" + f.getTitulo() + "]");
        Genero g = console.escolher("Gênero", Genero.values());
        String cl = console.linha("Classificação [" + f.getClassificacao() + "]");
        String du = console.linha("Duração [" + f.getDuracao() + "]");
        try {
            cinema.alterarFilme(usuario, f.getId(),
                    titulo.isEmpty() ? f.getTitulo() : titulo, g,
                    cl.isEmpty() ? f.getClassificacao() : Integer.parseInt(cl),
                    du.isEmpty() ? f.getDuracao() : Integer.parseInt(du));
        } catch (NumberFormatException e) {
            throw new DadosInvalidosException("Classificação e duração devem ser inteiros.");
        }
        console.escrever("Filme alterado: " + f);
    }

    private void adicionarSessao() {
        int idFilme = console.inteiro("ID do filme");
        cinema.buscarFilme(idFilme);
        TipoSala tipo = switch (console.inteiro("Tipo (1-Normal, 2-VIP, 3-D-BOX)", 1, 3)) {
            case 1 -> TipoSala.NORMAL;
            case 2 -> TipoSala.VIP;
            default -> TipoSala.DBOX;
        };
        int numero = console.inteiro("Número da sala");
        int capacidade = console.inteiro("Capacidade");
        LocalTime h = console.hora("Horário");
        boolean tresD = console.confirmar("3D?");
        boolean atendimento = tipo == TipoSala.VIP && console.confirmar("Atendimento na poltrona?");
        var sessao = cinema.adicionarSessao(usuario, idFilme,
                id -> new Sala(id, numero, capacidade, h, tresD, tipo, atendimento));
        console.escrever("Sessão criada: " + sessao);
    }

    private void cadastrarCombo() {
        String nome = console.texto("Nome do combo");
        console.escrever("Pipoca:");
        Tamanho tp = console.escolher("Tamanho da pipoca", Tamanho.values());
        console.escrever("Refrigerante:");
        Tamanho tr = console.escolher("Tamanho do refrigerante", Tamanho.values());
        double preco = console.decimal("Preço promocional");
        LocalDate ini = console.data("Início");
        LocalDate fim = console.data("Fim");
        console.escrever("Combo cadastrado: " + cinema.cadastrarCombo(usuario, nome, tp, tr, preco, ini, fim));
    }

    private void listarCombosComIndice() {
        List<Combo> cs = cinema.getLanchonete().listarCombos();
        if (cs.isEmpty())
            throw new OperacaoNaoPermitidaException("Nenhum combo cadastrado.");
        for (int i = 0; i < cs.size(); i++)
            console.escrever(i + " - " + cs.get(i));
    }
}
