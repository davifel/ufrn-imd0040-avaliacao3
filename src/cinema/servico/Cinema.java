package cinema.servico;

/* import cinema.dominio.Admin; */
/* import cinema.dominio.Cliente; */
import cinema.dominio.Combo;
import cinema.dominio.Compra;
import cinema.dominio.Credencial;
import cinema.dominio.Filme;
import cinema.dominio.Ingresso;
import cinema.dominio.Lanchonete;
import cinema.dominio.Pagamento;
import cinema.dominio.Sala;
import cinema.dominio.Usuario;
import cinema.enums.*;
import cinema.excecoes.AcessoNegadoException;
import cinema.excecoes.AutenticacaoException;
import cinema.excecoes.ConflitoDeHorarioException;
import cinema.excecoes.EntidadeNaoEncontradaException;
import cinema.excecoes.OperacaoNaoPermitidaException;
import cinema.excecoes.SessaoEmAndamentoException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;

/**
 * Cinema — agregado raiz que orquestra usuários, filmes, sessões, lanchonete
 * e compras. Concentra as operações que envolvem <b>interação entre múltiplas
 * classes</b> (ex.: {@link #adicionarIngressos} liga Filme + Sala + Ingresso +
 * Compra; {@link #estornarCompra} liga Usuário + Compra + Sala).
 *
 * <p>O relógio ({@link Clock}) e o sorteio da oferta de combo são injetados,
 * para que os testes e a demonstração sejam determinísticos.</p>
 */
public class Cinema {
    /** Desconto adicional da oferta "ingresso + combo" sobre ingresso + combo. */
    public static final double DESCONTO_OFERTA = 0.10;
    /** Estorno só é aceito até este número de minutos antes da sessão. */
    public static final int ANTECEDENCIA_ESTORNO_MIN = 30;

    private final Map<String, Usuario> usuarios = new LinkedHashMap<>();
    private final Map<Integer, Filme> filmes = new LinkedHashMap<>();
    private final List<Compra> compras = new ArrayList<>();
    private Lanchonete lanchonete = new Lanchonete();
    private final Clock relogio;
    private final BooleanSupplier sorteioOferta;
    private int proximoIdFilme = 1;
    private int proximoIdSala = 1;
    private int proximoIdCompra = 1;

    public Cinema(Clock relogio, BooleanSupplier sorteioOferta) {
        this.relogio = relogio;
        this.sorteioOferta = sorteioOferta;
    }

    public LocalTime agora() {
        return LocalTime.now(relogio);
    }

    public LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    // =====================================================================
    // Autenticação
    // =====================================================================

    /** Regra: o e-mail é único no sistema. */
    /** Consertado para incluir apenas usuário  */
    public Usuario cadastrarCliente(String nome, String email, String senha, List<Genero> generos) {
        String chave = normalizar(email);
        if (usuarios.containsKey(chave))
            throw new OperacaoNaoPermitidaException("E-mail já cadastrado: " + chave);
        Usuario c = new Usuario(nome, chave, Credencial.criar(senha), TipoUsuario.CLIENTE, generos);
        usuarios.put(c.getEmail(), c);
        return c;
    }

    public Usuario login(String email, String senha) {
        Usuario u = usuarios.get(normalizar(email));
        if (u == null || !u.autenticar(senha))
            throw new AutenticacaoException("E-mail ou senha incorretos.");
        return u;
    }

    /** Garante que exista o administrador predefinido (admin@cinema.com / admin123). */
    public void garantirAdminPadrao() {
        /* boolean temAdmin = usuarios.values().stream().anyMatch(u -> u instanceof Admin); */
        boolean temAdmin = false;

        /*usuarios.forEach((nome, user) -> if(user.perfil() == "Admin") temAdmin = true);*/

        for (Map.Entry<String, Usuario> entry : usuarios.entrySet()) {
            /** System.out.println(entry.getKey() + " -> " + entry.getValue()); */
            if(Objects.equals(entry.getValue().perfil(), "Admin")){
                temAdmin = true;
                break;
            }
        }

        if (!temAdmin) {
            Usuario a = new Usuario("Administrador", "admin@cinema.com", Credencial.criar("admin123"), TipoUsuario.ADMIN , null,"ROOT-2026");
            usuarios.put(a.getEmail(), a);
        }
    }

    private static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    // =====================================================================
    // Filmes (CRUD)
    // =====================================================================

    /** Regra: não pode haver dois filmes com o mesmo título. */
    public Filme cadastrarFilme(Usuario u, String titulo, Genero genero, int classificacao,
                                int duracao, StatusFilme status) {
        u.exigir(Permissao.GERENCIAR_FILMES);
        exigirTituloUnico(titulo, -1);
        Filme f = new Filme(proximoIdFilme, titulo, genero, classificacao, duracao, status);
        proximoIdFilme++;
        filmes.put(f.getId(), f);
        return f;
    }

    public Filme buscarFilme(int id) {
        Filme f = filmes.get(id);
        if (f == null)
            throw new EntidadeNaoEncontradaException("Filme #" + id + " não encontrado.");
        return f;
    }

    public List<Filme> buscarPorTitulo(String trecho) {
        String t = trecho == null ? "" : trecho.trim().toLowerCase();
        return filmes.values().stream().filter(f -> f.getTitulo().toLowerCase().contains(t)).toList();
    }

    public List<Filme> listarFilmes() {
        return new ArrayList<>(filmes.values());
    }

    public List<Filme> listarEmCartaz() {
        return filmes.values().stream().filter(f -> f.getStatus() == StatusFilme.EXIBICAO).toList();
    }

    public void alterarFilme(Usuario u, int id, String titulo, Genero genero, int classificacao, int duracao) {
        u.exigir(Permissao.GERENCIAR_FILMES);
        Filme f = buscarFilme(id);
        exigirTituloUnico(titulo, id);
        if (duracao != f.getDuracao())
            exigirDuracaoSemConflito(f, duracao);
        f.setGenero(genero);            // valida D-BOX primeiro (pode lançar exceção)
        f.setTitulo(titulo);
        f.setClassificacao(classificacao);
        f.setDuracao(duracao);
    }

    public void alterarStatusFilme(Usuario u, int id, StatusFilme novo) {
        u.exigir(Permissao.GERENCIAR_FILMES);
        buscarFilme(id).alterarStatus(novo);
    }

    /**
     * Preserva os filmes em exibição no momento e os filmes referenciados por ingressos.
     */
    public void removerFilme(Usuario u, int id) {
        u.exigir(Permissao.GERENCIAR_FILMES);
        Filme f = buscarFilme(id);
        if (f.temSessaoEmAndamento(agora()))
            throw new SessaoEmAndamentoException("\"" + f.getTitulo() + "\" tem sessão em andamento agora.");
        if (f.temIngressosVendidos())
            throw new OperacaoNaoPermitidaException("\"" + f.getTitulo()
                    + "\" tem ingressos vendidos; altere o status para Finalizado em vez de remover.");
        if (compras.stream().flatMap(compra -> compra.getIngressos().stream())
                .anyMatch(ingresso -> ingresso.getFilme().getId() == id))
            throw new OperacaoNaoPermitidaException("\"" + f.getTitulo()
                    + "\" tem ingressos no histórico de compras. Altere o status para Finalizado.");
        filmes.remove(id);
    }

    private void exigirTituloUnico(String titulo, int idIgnorado) {
        if (titulo == null)
            return;
        boolean repetido = filmes.values().stream()
                .anyMatch(f -> f.getId() != idIgnorado && f.getTitulo().equalsIgnoreCase(titulo.trim()));
        if (repetido)
            throw new OperacaoNaoPermitidaException("Já existe um filme com o título \"" + titulo.trim() + "\".");
    }

    private void exigirDuracaoSemConflito(Filme f, int novaDuracao) {
        for (Sala s : f.getSessoes())
            for (Filme outro : filmes.values())
                for (Sala o : outro.getSessoes())
                    if (s.conflitaCom(o, novaDuracao, outro.getDuracao()))
                        throw new ConflitoDeHorarioException("Com " + novaDuracao + " min, a sessão #" + s.getId()
                                + " passaria a conflitar com \"" + outro.getTitulo() + "\" às " + o.getHorario() + ".");
    }

    // =====================================================================
    // Sessões
    // =====================================================================

    /**
     * Cria a sessão com o próximo id disponível. Regras: a sala física não pode
     * estar ocupada no intervalo (duração do filme + limpeza); o tipo de sala
     * precisa aceitar o filme; filme finalizado não recebe sessões.
     */
    public Sala adicionarSessao(Usuario u, int idFilme, IntFunction<Sala> fabrica) {
        u.exigir(Permissao.GERENCIAR_SESSOES);
        Filme filme = buscarFilme(idFilme);
        Sala nova = fabrica.apply(proximoIdSala);
        for (Filme outro : filmes.values())
            for (Sala s : outro.getSessoes())
                if (nova.conflitaCom(s, filme.getDuracao(), outro.getDuracao()))
                    throw new ConflitoDeHorarioException("A sala " + nova.getNumero() + " já está ocupada por \""
                            + outro.getTitulo() + "\" às " + s.getHorario() + " (" + outro.getDuracao()
                            + " min + " + Sala.MINUTOS_LIMPEZA + " min de limpeza).");
        filme.adicionarSessao(nova);
        proximoIdSala++;
        return nova;
    }

    /** Preserva as sessões em andamento e as sessões referenciadas por ingressos. */
    public void removerSessao(Usuario u, int idFilme, int idSala) {
        u.exigir(Permissao.GERENCIAR_SESSOES);
        Filme f = buscarFilme(idFilme);
        Sala s = f.buscarSessao(idSala);
        if (s.emAndamento(agora(), f.getDuracao()))
            throw new SessaoEmAndamentoException("A sessão #" + idSala + " (" + s.getHorario()
                    + ") está em andamento e não pode ser removida.");
        if (s.ingressosVendidos() > 0)
            throw new OperacaoNaoPermitidaException("A sessão #" + idSala + " tem " + s.ingressosVendidos()
                    + " ingresso(s) vendido(s).");
        if (compras.stream().flatMap(compra -> compra.getIngressos().stream())
                .anyMatch(ingresso -> ingresso.getFilme().getId() == idFilme
                        && ingresso.getSala().getId() == idSala))
            throw new OperacaoNaoPermitidaException("A sessão #" + idSala
                    + " tem ingressos no histórico de compras e precisa ser mantida.");
        f.removerSessao(s);
    }

    // =====================================================================
    // Recomendações
    // =====================================================================

    public List<Filme> recomendarPara(Usuario u) {
        u.exigir(Permissao.RECEBER_RECOMENDACOES);
        return listarEmCartaz().stream().filter(u::prefere).toList();
    }

    // =====================================================================
    // Compras (operações entre múltiplas classes)
    // =====================================================================

    public Compra iniciarCompra(Usuario u) {
        u.exigir(Permissao.COMPRAR_INGRESSOS);
        return new Compra(proximoIdCompra++, u, LocalDateTime.now(relogio));
    }

    /**
     * Reserva os assentos e adiciona os ingressos à compra. Regras: só filme em
     * exibição; não vende para sessão em andamento; não vende acima da lotação;
     * o preço vem do tipo de sala (polimorfismo) e fica congelado no Ingresso.
     */
    public Ingresso adicionarIngressos(Compra compra, int idFilme, int idSala, int quantidade) {
        Filme f = buscarFilme(idFilme);
        f.exigirVendaPermitida();
        Sala s = f.buscarSessao(idSala);
        if (s.emAndamento(agora(), f.getDuracao()))
            throw new SessaoEmAndamentoException("A sessão das " + s.getHorario() + " já começou.");
        s.reservar(quantidade);
        Ingresso ingresso = new Ingresso(f, s, quantidade, s.precoIngresso());
        try {
            compra.adicionarIngresso(ingresso);
        } catch (RuntimeException e) {
            s.liberar(quantidade);
            throw e;
        }
        return ingresso;
    }

    /**
     * Oferta esporádica: só em salas elegíveis (VIP e D-BOX), com combo ativo
     * na data de hoje e se o sorteio (50%) for favorável; uma vez por compra.
     */
    public Optional<Combo> ofertaCombo(Compra compra, Sala sala) {
        if (compra.isOfertaAplicada() || !sala.elegivelOfertaCombo())
            return Optional.empty();
        List<Combo> ativos = lanchonete.combosAtivos(hoje());
        if (ativos.isEmpty() || !sorteioOferta.getAsBoolean())
            return Optional.empty();
        return Optional.of(ativos.get(0));
    }

    /** Desconto = economia do combo + 10% sobre (ingressos da sessão + preço do combo). */
    public double aplicarOfertaCombo(Compra compra, Combo combo, Ingresso ingresso) {
        if (!combo.estaAtivo(hoje()))
            throw new OperacaoNaoPermitidaException("O combo \"" + combo.getNome() + "\" não está vigente.");
        double desconto = combo.economia() + (ingresso.subtotal() + combo.getPreco()) * DESCONTO_OFERTA;
        compra.aplicarDescontoOferta(desconto);
        compra.adicionarLanche(combo.getPipoca());
        compra.adicionarLanche(combo.getRefrigerante());
        return desconto;
    }

    public double adicionarCombo(Compra compra, Combo combo){
        if (!combo.estaAtivo(hoje()))
            throw new OperacaoNaoPermitidaException("O combo \"" + combo.getNome() + "\" não está vigente.");

        double desconto = combo.economia();
        compra.aplicarDescontoOferta(desconto);
        compra.adicionarLanche(combo.getPipoca());
        compra.adicionarLanche(combo.getRefrigerante());
        return combo.getPreco();
    }

    public void adicionarLanche(Compra compra, Produto produto, Tamanho tamanho) {
        compra.adicionarLanche(lanchonete.buscar(produto, tamanho));
    }

    public void fecharCompra(Compra compra) {
        compra.aguardarPagamento();
    }

    /** Paga e registra a compra no histórico. */
    public double pagarCompra(Compra compra, Pagamento pagamento) {
        double total = compra.pagar(pagamento);
        compras.add(compra);
        return total;
    }

    /** Desistência antes do pagamento: devolve os assentos reservados. */
    public void cancelarCompra(Compra compra) {
        compra.cancelar();
        liberarAssentos(compra);
    }

    /**
     * Estorno de compra paga. Regras: só o próprio comprador (ou quem tem
     * ESTORNAR_QUALQUER_COMPRA); só até 30 min antes de cada sessão; compra só
     * de lanches não é estornável (produto já entregue). Devolve os assentos.
     */
    public Compra estornarCompra(Usuario u, int idCompra) {
        Compra c = buscarCompra(idCompra);
        boolean dono = c.getComprador().getEmail().equals(u.getEmail());
        if (!dono && !u.possui(Permissao.ESTORNAR_QUALQUER_COMPRA))
            throw new AcessoNegadoException("Compra #" + idCompra + " pertence a outro usuário.");
        if (c.getIngressos().isEmpty())
            throw new OperacaoNaoPermitidaException("Compra só de lanches não pode ser estornada.");
        for (Ingresso i : c.getIngressos())
            if (i.getSala().minutosAteInicio(agora()) < ANTECEDENCIA_ESTORNO_MIN)
                throw new OperacaoNaoPermitidaException("Estorno só é permitido até " + ANTECEDENCIA_ESTORNO_MIN
                        + " min antes da sessão das " + i.getSala().getHorario() + ".");
        c.estornar();
        liberarAssentos(c);
        return c;
    }

    private void liberarAssentos(Compra c) {
        for (Ingresso i : c.getIngressos())
            i.getSala().liberar(i.getQuantidade());
    }

    public Compra buscarCompra(int id) {
        return compras.stream().filter(c -> c.getId() == id).findFirst()
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Compra #" + id + " não encontrada."));
    }

    public List<Compra> comprasDe(Usuario u) {
        return compras.stream().filter(c -> c.getComprador().getEmail().equals(u.getEmail())).toList();
    }

    // =====================================================================
    // Relatórios
    // =====================================================================

    public List<Compra> historico(Usuario u) {
        u.exigir(Permissao.VER_RELATORIOS);
        return Collections.unmodifiableList(compras);
    }

    public double faturamento(Usuario u) {
        u.exigir(Permissao.VER_RELATORIOS);
        return compras.stream().filter(c -> c.getEstado() == StatusCompra.PAGA)
                .mapToDouble(Compra::getTotalPago).sum();
    }

    public List<String> relatorioOcupacao(Usuario u) {
        u.exigir(Permissao.VER_RELATORIOS);
        List<String> linhas = new ArrayList<>();
        for (Filme f : filmes.values())
            for (Sala s : f.getSessoes())
                linhas.add(String.format("%-28s sala %d %-7s %s  %3d/%-3d vendidos (%5.1f%%)",
                        f.getTitulo(), s.getNumero(), s.getTipo(), s.getHorario(),
                        s.ingressosVendidos(), s.getLugaresMax(), s.ocupacao() * 100));
        return linhas;
    }

    // =====================================================================
    // Lanchonete (administração)
    // =====================================================================

    public Lanchonete getLanchonete() {
        return lanchonete;
    }

    public void alterarPrecoLanche(Usuario u, Produto p, Tamanho t, double preco) {
        u.exigir(Permissao.GERENCIAR_LANCHONETE);
        lanchonete.alterarPreco(p, t, preco);
    }

    public Combo cadastrarCombo(Usuario u, String nome, Tamanho tamPipoca, Tamanho tamRefri,
                                double preco, LocalDate inicio, LocalDate fim) {
        u.exigir(Permissao.GERENCIAR_LANCHONETE);
        Combo c = new Combo(nome, lanchonete.buscar(Produto.PIPOCA, tamPipoca),
                lanchonete.buscar(Produto.REFRIGERANTE, tamRefri), preco, inicio, fim);
        lanchonete.adicionarCombo(c);
        return c;
    }

    public void redefinirCombo(Usuario u, int indice, double preco, LocalDate inicio, LocalDate fim) {
        u.exigir(Permissao.GERENCIAR_LANCHONETE);
        lanchonete.buscarCombo(indice).redefinirPromocao(preco, inicio, fim);
    }

    public void removerCombo(Usuario u, int indice) {
        u.exigir(Permissao.GERENCIAR_LANCHONETE);
        lanchonete.removerCombo(indice);
    }

    // =====================================================================
    // Dados iniciais e restauração (usados por Main/Repositorio)
    // =====================================================================

    /** Exemplos criados na primeira execução (sem dados salvos). */
    public void carregarExemplos() {
        /*Usuario admin = usuarios.values().stream().filter(x -> x instanceof Admin).findFirst().orElseThrow();*/
        Usuario admin = null;
        for (Map.Entry<String, Usuario> entry : usuarios.entrySet()) {
            /** System.out.println(entry.getKey() + " -> " + entry.getValue()); */
            if(Objects.equals(entry.getValue().perfil(), "Admin")){
                admin = entry.getValue();
                break;
            }
        }
        if(admin == null){
            throw new EntidadeNaoEncontradaException("Admin não existe.");
        }

        Filme a = cadastrarFilme(admin, "Velozes e Furiosos", Genero.ACAO, 14, 130, StatusFilme.EXIBICAO);
        adicionarSessao(admin, a.getId(), id -> new Sala(id, 1, 120, LocalTime.of(18, 0), false, TipoSala.NORMAL, false));
        adicionarSessao(admin, a.getId(), id -> new Sala(id, 3, 40, LocalTime.of(20, 30), true, TipoSala.DBOX, false));
        Filme b = cadastrarFilme(admin, "Divertida Mente 2", Genero.ANIMACAO, 0, 100, StatusFilme.EXIBICAO);
        adicionarSessao(admin, b.getId(), id -> new Sala(id, 2, 30, LocalTime.of(16, 0), true, TipoSala.VIP, true));
        adicionarSessao(admin, b.getId(), id -> new Sala(id, 1, 120, LocalTime.of(14, 0), false, TipoSala.NORMAL, false));
        cadastrarFilme(admin, "Duna: Parte Três", Genero.FICCAO_CIENTIFICA, 14, 165, StatusFilme.PREVENDA);
        if (lanchonete.listarCombos().isEmpty())
            cadastrarCombo(admin, "Combo Clássico", Tamanho.M, Tamanho.M, 22.0, hoje().minusDays(1), hoje().plusDays(30));
    }

    public Collection<Usuario> getUsuarios() {
        return Collections.unmodifiableCollection(usuarios.values());
    }

    public List<Compra> getCompras() {
        return Collections.unmodifiableList(compras);
    }

    public void restaurarUsuario(Usuario u) {
        usuarios.put(u.getEmail(), u);
    }

    public void restaurarFilme(Filme f) {
        filmes.put(f.getId(), f);
    }

    public void restaurarCompra(Compra c) {
        compras.add(c);
    }

    public void restaurarLanchonete(Lanchonete l) {
        this.lanchonete = l;
    }

    public Usuario buscarUsuario(String email) {
        Usuario u = usuarios.get(normalizar(email));
        if (u == null)
            throw new EntidadeNaoEncontradaException("Usuário " + email + " não encontrado.");
        return u;
    }

    /** Recalcula os próximos ids para não colidir com os dados carregados. */
    public void recalcularContadores() {
        proximoIdFilme = filmes.keySet().stream().mapToInt(i -> i).max().orElse(0) + 1;
        proximoIdSala = filmes.values().stream().flatMap(f -> f.getSessoes().stream())
                .mapToInt(Sala::getId).max().orElse(0) + 1;
        proximoIdCompra = compras.stream().mapToInt(Compra::getId).max().orElse(0) + 1;
    }
}
