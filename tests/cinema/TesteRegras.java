package cinema;

import cinema.dominio.Combo;
import cinema.dominio.Compra;
import cinema.dominio.Credencial;
import cinema.dominio.Filme;
import cinema.dominio.Ingresso;
import cinema.dominio.PagamentoAVista;
import cinema.dominio.PagamentoCartao;
import cinema.dominio.Sala;
import cinema.dominio.Usuario;
import cinema.enums.Genero;
import cinema.enums.TipoSala;
import cinema.enums.TipoUsuario;
import cinema.enums.Produto;
import cinema.enums.StatusCompra;
import cinema.enums.StatusFilme;
import cinema.enums.Tamanho;
import cinema.excecoes.AcessoNegadoException;
import cinema.excecoes.AutenticacaoException;
import cinema.excecoes.ConflitoDeHorarioException;
import cinema.excecoes.DadosInvalidosException;
import cinema.excecoes.FilmeIndisponivelException;
import cinema.excecoes.LugaresInsuficientesException;
import cinema.excecoes.OperacaoNaoPermitidaException;
import cinema.excecoes.SalaIncompativelException;
import cinema.excecoes.SessaoEmAndamentoException;
import cinema.excecoes.TransicaoInvalidaException;
import cinema.persistencia.Repositorio;
import cinema.servico.Cinema;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

public class TesteRegras {
    private static int ok = 0;

    interface Bloco {
        void rodar() throws Exception;
    }

    // ---------------- mini-framework ----------------

    static void checar(boolean cond, String msg) {
        if (!cond)
            throw new AssertionError(msg);
    }

    static void igual(double esperado, double obtido, String msg) {
        checar(Math.abs(esperado - obtido) < 0.001, msg + " (esperado " + esperado + ", obtido " + obtido + ")");
    }

    static void erra(Class<? extends Exception> tipo, Bloco b) {
        try {
            b.rodar();
        } catch (Exception e) {
            if (tipo.isInstance(e))
                return;
            throw new AssertionError("esperava " + tipo.getSimpleName() + ", veio " + e);
        }
        throw new AssertionError("esperava " + tipo.getSimpleName() + ", não lançou");
    }

    static void teste(String nome, Bloco b) {
        try {
            b.rodar();
            ok++;
            System.out.println("  ok    " + nome);
        } catch (Throwable t) {
            System.out.println("  FALHA " + nome + ": " + t.getMessage());
            System.exit(1);
        }
    }

    // ---------------- cenário ----------------

    static Clock relogio(String hhmm) {
        ZoneId z = ZoneId.systemDefault();
        return Clock.fixed(LocalDate.now().atTime(LocalTime.parse(hhmm)).atZone(z).toInstant(), z);
    }

    static Cinema cinema(String hhmm) {
        Cinema c = new Cinema(relogio(hhmm), () -> true);
        c.garantirAdminPadrao();
        c.carregarExemplos();
        return c;
    }

    static Usuario admin(Cinema c) {
        return c.login("admin@cinema.com", "admin123");
    }

    static Usuario cliente(Cinema c) {
        return c.cadastrarCliente("Ana", "ana@ex.com", "1234", List.of(Genero.ACAO));
    }

    // ---------------- testes ----------------

    public static void main(String[] args) {
        System.out.println("== Regras de negócio ==");

        teste("preço do ingresso varia por tipo de sala", () -> {
            LocalTime noite = LocalTime.of(20, 0), tarde = LocalTime.of(15, 0);
            igual(20.0, new Sala(1, 1, 10, noite, false, TipoSala.NORMAL, false).precoIngresso(), "normal 2D noite");
            igual(16.0, new Sala(1, 1, 10, tarde, false, TipoSala.NORMAL, false).precoIngresso(), "normal matinê -20%");
            igual(48.0, new Sala(1, 1, 10, noite, true, TipoSala.VIP, true).precoIngresso(), "VIP 3D c/ atendimento");
            igual(30.0, new Sala(1, 1, 10, noite, false, TipoSala.DBOX, false).precoIngresso(), "D-BOX 2D");
        });

        teste("pagamento é polimórfico (à vista x cartão)", () -> {
            igual(90.0, new PagamentoAVista(100).calcularTotal(), "à vista -10%");
            igual(100.0, new PagamentoCartao(100, 1).calcularTotal(), "cartão 1x");
            igual(103.0, new PagamentoCartao(100, 3).calcularTotal(), "cartão 3x +3%");
            erra(DadosInvalidosException.class, () -> new PagamentoCartao(100, 7));
        });

        teste("permissões diferem por perfil (autorização)", () -> {
            Cinema c = cinema("10:00");
            Usuario ana = cliente(c);
            erra(AcessoNegadoException.class, () -> c.cadastrarFilme(ana, "X", Genero.DRAMA, 0, 90, StatusFilme.EXIBICAO));
            erra(AcessoNegadoException.class, () -> c.faturamento(ana));
            checar(c.recomendarPara(admin(c)).isEmpty(), "admin sem gêneros favoritos");
            checar(c.recomendarPara(ana).size() == 1, "Ana (Ação) recebe 1 recomendação");
        });

        teste("autenticação: senha com hash, e-mail único, login inválido", () -> {
            Cinema c = cinema("10:00");
            Usuario ana = cliente(c);
            checar(!ana.getCredencial().getHash().equals("1234"), "senha não fica em texto puro");
            erra(OperacaoNaoPermitidaException.class, () -> c.cadastrarCliente("Outra", "ANA@ex.com", "9999", List.of()));
            erra(AutenticacaoException.class, () -> c.login("ana@ex.com", "errada"));
            checar(c.login("ana@ex.com", "1234") == ana, "login correto");
        });

        teste("cliente escolhe no máximo 2 gêneros, sem repetir", () -> {
            Credencial cr = Credencial.criar("1234");
            erra(DadosInvalidosException.class, () -> new Usuario("A", "a@b.com", cr, TipoUsuario.CLIENTE,
                    List.of(Genero.ACAO, Genero.DRAMA, Genero.TERROR)));
            erra(DadosInvalidosException.class, () -> new Usuario("A", "a@b.com", cr, TipoUsuario.CLIENTE, List.of(Genero.ACAO, Genero.ACAO)));
        });

        teste("D-BOX só aceita filme intenso e bloqueia troca de gênero", () -> {
            Cinema c = cinema("10:00");
            Usuario adm = admin(c);
            Filme anim = c.buscarFilme(2); // Divertida Mente 2 (Animação)
            erra(SalaIncompativelException.class, () -> c.adicionarSessao(adm, anim.getId(),
                    id -> new Sala(id, 9, 20, LocalTime.of(22, 0), false, TipoSala.DBOX, false)));
            Filme acao = c.buscarFilme(1); // tem sessão D-BOX
            erra(SalaIncompativelException.class, () -> c.alterarFilme(adm, 1, acao.getTitulo(), Genero.COMEDIA, 14, 130));
        });

        teste("conflito de horário considera duração + limpeza", () -> {
            Cinema c = cinema("10:00");
            Usuario adm = admin(c);
            // sala 1 tem "Velozes" 18:00 (130 min) → ocupada até 20:25
            erra(ConflitoDeHorarioException.class, () -> c.adicionarSessao(adm, 2,
                    id -> new Sala(id, 1, 50, LocalTime.of(20, 0), false, TipoSala.NORMAL, false)));
            Sala ok = c.adicionarSessao(adm, 2, id -> new Sala(id, 1, 50, LocalTime.of(20, 30), false, TipoSala.NORMAL, false));
            checar(ok.getId() > 0, "sessão após a limpeza é aceita");
        });

        teste("status do filme só avança; filme fora de exibição não vende", () -> {
            Cinema c = cinema("10:00");
            Usuario adm = admin(c);
            Usuario ana = cliente(c);
            Filme duna = c.buscarFilme(3); // pré-venda
            erra(FilmeIndisponivelException.class, () -> c.adicionarIngressos(c.iniciarCompra(ana), 3, 1, 1));
            c.alterarStatusFilme(adm, 3, StatusFilme.FINALIZADO);
            erra(TransicaoInvalidaException.class, () -> c.alterarStatusFilme(adm, 3, StatusFilme.EXIBICAO));
            erra(FilmeIndisponivelException.class, () -> c.adicionarSessao(adm, duna.getId(),
                    id -> new Sala(id, 5, 50, LocalTime.of(10, 0), false, TipoSala.NORMAL, false)));
        });

        teste("não vende acima da lotação nem quantidade <= 0", () -> {
            Cinema c = cinema("10:00");
            Usuario ana = cliente(c);
            erra(LugaresInsuficientesException.class, () -> c.adicionarIngressos(c.iniciarCompra(ana), 1, 2, 41));
            erra(DadosInvalidosException.class, () -> c.adicionarIngressos(c.iniciarCompra(ana), 1, 2, 0));
        });

        teste("máquina de estados da compra", () -> {
            Cinema c = cinema("10:00");
            Usuario ana = cliente(c);
            Compra vazia = c.iniciarCompra(ana);
            erra(OperacaoNaoPermitidaException.class, vazia::aguardarPagamento);
            Compra k = c.iniciarCompra(ana);
            c.adicionarIngressos(k, 1, 1, 2);
            erra(TransicaoInvalidaException.class, () -> k.pagar(new PagamentoAVista(k.totalBase())));
            c.fecharCompra(k);
            erra(TransicaoInvalidaException.class, () -> c.adicionarLanche(k, Produto.PIPOCA, Tamanho.P));
            erra(OperacaoNaoPermitidaException.class, () -> c.pagarCompra(k, new PagamentoAVista(1)));
            c.pagarCompra(k, new PagamentoAVista(k.totalBase()));
            checar(k.getEstado() == StatusCompra.PAGA, "paga");
            erra(TransicaoInvalidaException.class, () -> c.cancelarCompra(k));
        });

        teste("cancelar compra devolve assentos", () -> {
            Cinema c = cinema("10:00");
            Usuario ana = cliente(c);
            Sala s = c.buscarFilme(1).buscarSessao(1);
            Compra k = c.iniciarCompra(ana);
            c.adicionarIngressos(k, 1, 1, 5);
            checar(s.getLugares() == 115, "reservou 5");
            c.cancelarCompra(k);
            checar(s.getLugares() == 120, "liberou 5");
        });

        teste("oferta de combo: só VIP/D-BOX, uma vez, com desconto correto", () -> {
            Cinema c = cinema("10:00");
            Usuario ana = cliente(c);
            Compra k = c.iniciarCompra(ana);
            Ingresso normal = c.adicionarIngressos(k, 1, 1, 1);
            checar(c.ofertaCombo(k, normal.getSala()).isEmpty(), "sala normal não tem oferta");
            Ingresso dbox = c.adicionarIngressos(k, 1, 2, 2); // D-BOX 3D: 35 cada
            Combo combo = c.ofertaCombo(k, dbox.getSala()).orElseThrow();
            double d = c.aplicarOfertaCombo(k, combo, dbox);
            igual(3.5 + (70 + 22) * 0.10, d, "economia 3,50 + 10% de (70 + 22)");
            checar(c.ofertaCombo(k, dbox.getSala()).isEmpty(), "oferta não se repete");
        });

        teste("combo precisa ser vantajoso e ter período válido", () -> {
            Cinema c = cinema("10:00");
            Usuario adm = admin(c);
            LocalDate h = LocalDate.now();
            erra(OperacaoNaoPermitidaException.class, () -> c.cadastrarCombo(adm, "Caro", Tamanho.P, Tamanho.P, 50, h, h));
            erra(DadosInvalidosException.class, () -> c.cadastrarCombo(adm, "Data", Tamanho.P, Tamanho.P, 10, h, h.minusDays(1)));
            erra(OperacaoNaoPermitidaException.class, () -> c.cadastrarCombo(adm, "Combo Clássico", Tamanho.G, Tamanho.G, 30, h, h));
        });

        teste("preço da lanchonete respeita P <= M <= G", () -> {
            Cinema c = cinema("10:00");
            Usuario adm = admin(c);
            erra(OperacaoNaoPermitidaException.class, () -> c.alterarPrecoLanche(adm, Produto.PIPOCA, Tamanho.M, 25));
            c.alterarPrecoLanche(adm, Produto.PIPOCA, Tamanho.M, 18);
            igual(18, c.getLanchonete().buscar(Produto.PIPOCA, Tamanho.M).getPreco(), "M alterado");
        });

        teste("compra congela o preço do lanche", () -> {
            Cinema c = cinema("10:00");
            Usuario adm = admin(c);
            Usuario ana = cliente(c);
            Compra k = c.iniciarCompra(ana);
            c.adicionarLanche(k, Produto.PIPOCA, Tamanho.P);
            c.alterarPrecoLanche(adm, Produto.PIPOCA, Tamanho.P, 12);
            igual(10, k.totalBase(), "compra manteve R$ 10");
        });

        teste("sessão em andamento / com vendas não pode ser removida", () -> {
            Cinema c = cinema("18:30"); // Velozes 18:00 está passando
            Usuario adm = admin(c);
            erra(SessaoEmAndamentoException.class, () -> c.removerSessao(adm, 1, 1));
            erra(SessaoEmAndamentoException.class, () -> c.removerFilme(adm, 1));
            erra(SessaoEmAndamentoException.class, () -> c.adicionarIngressos(c.iniciarCompra(adm), 1, 1, 1));
            Compra k = c.iniciarCompra(adm);
            c.adicionarIngressos(k, 1, 2, 1); // D-BOX 20:30
            erra(OperacaoNaoPermitidaException.class, () -> c.removerSessao(adm, 1, 2));
        });

        teste("estorno: só o dono, até 30 min antes, devolve assentos", () -> {
            Cinema cedo = cinema("10:00");
            Usuario ana = cliente(cedo);
            Usuario bob = cedo.cadastrarCliente("Bob", "bob@ex.com", "1234", List.of());
            Compra k = cedo.iniciarCompra(ana);
            cedo.adicionarIngressos(k, 1, 1, 3);
            cedo.fecharCompra(k);
            cedo.pagarCompra(k, new PagamentoCartao(k.totalBase(), 2));
            erra(AcessoNegadoException.class, () -> cedo.estornarCompra(bob, k.getId()));
            cedo.estornarCompra(ana, k.getId());
            checar(k.getEstado() == StatusCompra.ESTORNADA, "estornada");
            checar(cedo.buscarFilme(1).buscarSessao(1).getLugares() == 120, "assentos devolvidos");

            Cinema tarde = cinema("17:45"); // sessão das 18:00 começa em 15 min
            Usuario ana2 = cliente(tarde);
            Compra k2 = tarde.iniciarCompra(ana2);
            tarde.adicionarIngressos(k2, 1, 1, 1);
            tarde.fecharCompra(k2);
            tarde.pagarCompra(k2, new PagamentoAVista(k2.totalBase()));
            erra(OperacaoNaoPermitidaException.class, () -> tarde.estornarCompra(ana2, k2.getId()));
        });

        teste("persistência: salva e recarrega tudo (inclusive compras)", () -> {
            Path pasta = Files.createTempDirectory("cinema-teste");
            Cinema c = cinema("10:00");
            Usuario ana = cliente(c);
            Compra k = c.iniciarCompra(ana);
            c.adicionarIngressos(k, 1, 2, 2);
            c.adicionarLanche(k, Produto.REFRIGERANTE, Tamanho.G);
            c.fecharCompra(k);
            c.pagarCompra(k, new PagamentoCartao(k.totalBase(), 3));
            Repositorio repo = new Repositorio(pasta);
            repo.salvar(c);

            Cinema r = repo.carregar(relogio("10:00"), () -> false);
            checar(r.listarFilmes().size() == 3, "3 filmes");
            checar(r.buscarFilme(1).buscarSessao(2).getLugares() == 38, "assentos vendidos persistidos");
            checar(r.login("ana@ex.com", "1234").perfil().equals("Cliente"), "cliente com senha (hash) recarregado");
            checar(r.login("admin@cinema.com", "admin123").perfil().equals("Admin"), "admin recarregado");
            Compra rk = r.buscarCompra(k.getId());
            igual(k.getTotalPago(), rk.getTotalPago(), "total pago");
            checar(rk.getIngressos().get(0).getSala() == r.buscarFilme(1).buscarSessao(2), "ingresso religado à sessão");
            r.estornarCompra(r.login("ana@ex.com", "1234"), k.getId());
            checar(r.buscarFilme(1).buscarSessao(2).getLugares() == 40, "estorno após recarga devolve assentos");
            Compra nova = r.iniciarCompra(r.login("ana@ex.com", "1234"));
            checar(nova.getId() > k.getId(), "contador de ids restaurado");
        });

        teste("estorno preserva filme e sessão referenciados no histórico", () -> {
            Cinema c = cinema("10:00");
            Usuario adm = admin(c);
            Usuario ana = cliente(c);
            Compra compra = c.iniciarCompra(ana);
            c.adicionarIngressos(compra, 1, 2, 1);
            c.fecharCompra(compra);
            c.pagarCompra(compra, new PagamentoAVista(compra.totalBase()));
            c.estornarCompra(ana, compra.getId());

            checar(c.buscarFilme(1).buscarSessao(2).ingressosVendidos() == 0,
                    "o estorno liberou o assento");
            erra(OperacaoNaoPermitidaException.class, () -> c.removerSessao(adm, 1, 2));
            erra(OperacaoNaoPermitidaException.class, () -> c.removerFilme(adm, 1));
            c.removerSessao(adm, 1, 1);
            c.removerFilme(adm, 3);

            Repositorio repo = new Repositorio(Files.createTempDirectory("cinema-teste-estorno"));
            repo.salvar(c);
            Cinema recarregado = repo.carregar(relogio("10:00"), () -> false);
            Compra historico = recarregado.buscarCompra(compra.getId());
            checar(historico.getEstado() == StatusCompra.ESTORNADA, "estorno preservado");
            checar(historico.getIngressos().get(0).getSala() == recarregado.buscarFilme(1).buscarSessao(2),
                    "ingresso histórico associado à sessão após reabrir");
        });

        System.out.println("RESULTADO: " + ok + " testes passaram");
    }
}
