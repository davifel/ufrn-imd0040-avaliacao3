package cinema.persistencia;

/** import cinema.dominio.Admin;
import cinema.dominio.Cliente&; */
import cinema.dominio.Combo;
import cinema.dominio.Compra;
import cinema.dominio.Credencial;
import cinema.dominio.Filme;
import cinema.dominio.Ingresso;
import cinema.dominio.ItemLanchonete;
import cinema.dominio.Lanchonete;
import cinema.dominio.Pagamento;
import cinema.dominio.PagamentoAVista;
import cinema.dominio.PagamentoCartao;
import cinema.dominio.Sala;
import cinema.dominio.Usuario;
import cinema.enums.*;
import cinema.excecoes.PersistenciaException;
import cinema.servico.Cinema;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Persistência em arquivos de texto (um registro por linha, campos separados
 * por ';', textos com URL-encoding). Salva o estado do cinema em
 * {@code data/*.txt} e o recarrega na inicialização.
 *
 * <pre>
 * usuarios.txt    U;CLIENTE|ADMIN;nome;email;salt;hash;generos|codigoAdmin
 * filmes.txt      F;id;titulo;genero;classificacao;duracao;status
 *                 S;tipo;id;numero;capacidade;livres;horario;3d;atendimento   (sessões do F anterior)
 * lanchonete.txt  P;produto;tamanho;preco
 *                 K;nome;tamPipoca;tamRefri;preco;inicio;fim
 * compras.txt     C;id;email;dataHora;estado;desconto;oferta;forma;parcelas;valorBase;totalPago
 *                 I;idFilme;idSala;quantidade;precoUnitario                  (itens da C anterior)
 *                 L;produto;tamanho;preco
 * </pre>
 *
 * As compras guardam só os ids de filme/sessão e o e-mail do comprador; ao
 * carregar, as referências são religadas aos objetos já reconstruídos. Cada
 * arquivo é gravado num temporário e depois substituído (escrita atômica).
 */
public class Repositorio {
    private final Path pasta;
    private final Path arqUsuarios;
    private final Path arqFilmes;
    private final Path arqLanchonete;
    private final Path arqCompras;

    public Repositorio(Path pasta) {
        this.pasta = pasta;
        this.arqUsuarios = pasta.resolve("usuarios.txt");
        this.arqFilmes = pasta.resolve("filmes.txt");
        this.arqLanchonete = pasta.resolve("lanchonete.txt");
        this.arqCompras = pasta.resolve("compras.txt");
    }

    // =====================================================================
    // Salvar
    // =====================================================================

    public void salvar(Cinema cinema) {
        try {
            Files.createDirectories(pasta);
            gravar(arqUsuarios, linhasUsuarios(cinema));
            gravar(arqFilmes, linhasFilmes(cinema));
            gravar(arqLanchonete, linhasLanchonete(cinema.getLanchonete()));
            gravar(arqCompras, linhasCompras(cinema));
        } catch (IOException e) {
            throw new PersistenciaException("Falha ao salvar os dados: " + e.getMessage(), e);
        }
    }

    private List<String> linhasUsuarios(Cinema cinema) {
        List<String> ls = new ArrayList<>();
        for (Usuario u : cinema.getUsuarios()) {
            String perfil, extra;
            if (Objects.equals(u.perfil(), "Cliente")) {
                perfil = "CLIENTE";
                extra = String.join(",", u.getGenerosPreferidos().stream().map(Enum::name).toList());
            } else if (Objects.equals(u.perfil(), "Admin")) {
                perfil = "ADMIN";
                extra = enc(u.getCodigoAdmin());
            } else {
                continue;
            }
            ls.add(String.join(";", "U", perfil, enc(u.getNome()), enc(u.getEmail()),
                    u.getCredencial().getSalt(), u.getCredencial().getHash(), extra));
        }
        return ls;
    }

    private List<String> linhasFilmes(Cinema cinema) {
        List<String> ls = new ArrayList<>();
        for (Filme f : cinema.listarFilmes()) {
            ls.add(String.join(";", "F", str(f.getId()), enc(f.getTitulo()), f.getGenero().name(),
                    str(f.getClassificacao()), str(f.getDuracao()), f.getStatus().name()));
            for (Sala s : f.getSessoes()) {
                ls.add(String.join(";", "S", s.getTipo().name(), str(s.getId()), str(s.getNumero()),
                        str(s.getLugaresMax()), str(s.getLugares()), s.getHorario().toString(),
                        str(s.isTresD()), str(s.isComAtendimento())));
            }
        }
        return ls;
    }

    private List<String> linhasLanchonete(Lanchonete l) {
        List<String> ls = new ArrayList<>();
        for (ItemLanchonete i : l.listarItens())
            ls.add(String.join(";", "P", i.getProduto().name(), i.getTamanho().name(), str(i.getPreco())));
        for (Combo c : l.listarCombos())
            ls.add(String.join(";", "K", enc(c.getNome()), c.getPipoca().getTamanho().name(),
                    c.getRefrigerante().getTamanho().name(), str(c.getPreco()),
                    c.getInicio().toString(), c.getFim().toString()));
        return ls;
    }

    private List<String> linhasCompras(Cinema cinema) {
        List<String> ls = new ArrayList<>();
        for (Compra c : cinema.getCompras()) {
            Pagamento p = c.getPagamento();
            int parcelas = p instanceof PagamentoCartao pc ? pc.getParcelas() : 1;
            ls.add(String.join(";", "C", str(c.getId()), enc(c.getComprador().getEmail()),
                    c.getDataHora().toString(), c.getEstado().name(), str(c.getDesconto()),
                    str(c.isOfertaAplicada()), p.forma().name(), str(parcelas),
                    str(p.getValorBase()), str(c.getTotalPago())));
            for (Ingresso i : c.getIngressos())
                ls.add(String.join(";", "I", str(i.getFilme().getId()), str(i.getSala().getId()),
                        str(i.getQuantidade()), str(i.getPrecoUnitario())));
            for (ItemLanchonete l : c.getLanches())
                ls.add(String.join(";", "L", l.getProduto().name(), l.getTamanho().name(), str(l.getPreco())));
        }
        return ls;
    }

    // =====================================================================
    // Carregar
    // =====================================================================

    /** Reconstrói o cinema a partir dos arquivos (ou um cinema vazio na 1ª execução). */
    public Cinema carregar(Clock relogio, BooleanSupplier sorteioOferta) {
        Cinema cinema = new Cinema(relogio, sorteioOferta);
        carregarUsuarios(cinema);
        carregarFilmes(cinema);
        carregarLanchonete(cinema);
        carregarCompras(cinema);
        cinema.garantirAdminPadrao();
        cinema.recalcularContadores();
        return cinema;
    }

    public boolean existemDados() {
        return Files.exists(arqFilmes);
    }

    private void carregarUsuarios(Cinema cinema) {
        for (Linha l : ler(arqUsuarios)) {
            String[] c = l.campos;
            Credencial cred = Credencial.restaurar(c[4], c[5]);
            Usuario u = switch (c[1]) {
                case "CLIENTE" -> {
                    List<Genero> gs = new ArrayList<>();
                    if (!c[6].isBlank())
                        for (String g : c[6].split(","))
                            gs.add(Genero.valueOf(g));
                    yield new Usuario(dec(c[2]), dec(c[3]), cred, TipoUsuario.CLIENTE, gs);
                }
                case "ADMIN" -> new Usuario(dec(c[2]), dec(c[3]), cred, TipoUsuario.ADMIN, null, dec(c[6]));
                default -> throw l.erro("perfil desconhecido: " + c[1]);
            };
            cinema.restaurarUsuario(u);
        }
    }

    private void carregarFilmes(Cinema cinema) {
        Filme atual = null;
        for (Linha l : ler(arqFilmes)) {
            String[] c = l.campos;
            try {
                switch (c[0]) {
                    case "F" -> {
                        atual = new Filme(Integer.parseInt(c[1]), dec(c[2]), Genero.valueOf(c[3]),
                                Integer.parseInt(c[4]), Integer.parseInt(c[5]), StatusFilme.valueOf(c[6]));
                        cinema.restaurarFilme(atual);
                    }
                    case "S" -> {
                        if (atual == null)
                            throw l.erro("sessão sem filme associado");
                        atual.restaurarSessao(lerSala(c));
                    }
                    default -> throw l.erro("registro desconhecido: " + c[0]);
                }
            } catch (PersistenciaException e) {
                throw e;
            } catch (RuntimeException e) {
                throw l.erro(e.getMessage());
            }
        }
    }

    private Sala lerSala(String[] c) {
        int id = Integer.parseInt(c[2]), numero = Integer.parseInt(c[3]);
        int capacidade = Integer.parseInt(c[4]), livres = Integer.parseInt(c[5]);
        LocalTime horario = LocalTime.parse(c[6]);
        boolean tresD = Boolean.parseBoolean(c[7]), atendimento = Boolean.parseBoolean(c[8]);
        TipoSala tipo = TipoSala.valueOf(c[1]);
        return new Sala(id, numero, capacidade, livres, horario, tresD, tipo, atendimento);
    }

    private void carregarLanchonete(Cinema cinema) {
        List<Linha> linhas = ler(arqLanchonete);
        if (linhas.isEmpty())
            return; // 1ª execução: mantém os preços padrão
        Lanchonete lanchonete = new Lanchonete();
        for (Linha l : linhas) {
            String[] c = l.campos;
            try {
                switch (c[0]) {
                    case "P" -> lanchonete.buscar(Produto.valueOf(c[1]), Tamanho.valueOf(c[2]))
                            .setPreco(Double.parseDouble(c[3]));
                    case "K" -> lanchonete.adicionarCombo(new Combo(dec(c[1]),
                            lanchonete.buscar(Produto.PIPOCA, Tamanho.valueOf(c[2])),
                            lanchonete.buscar(Produto.REFRIGERANTE, Tamanho.valueOf(c[3])),
                            Double.parseDouble(c[4]), LocalDate.parse(c[5]), LocalDate.parse(c[6])));
                    default -> throw l.erro("registro desconhecido: " + c[0]);
                }
            } catch (PersistenciaException e) {
                throw e;
            } catch (RuntimeException e) {
                throw l.erro(e.getMessage());
            }
        }
        cinema.restaurarLanchonete(lanchonete);
    }

    private void carregarCompras(Cinema cinema) {
        CompraEmLeitura atual = null;
        for (Linha l : ler(arqCompras)) {
            String[] c = l.campos;
            try {
                switch (c[0]) {
                    case "C" -> {
                        if (atual != null)
                            atual.restaurarEm(cinema);
                        atual = new CompraEmLeitura(c, cinema);
                    }
                    case "I" -> {
                        Filme f = cinema.buscarFilme(Integer.parseInt(c[1]));
                        Sala s = f.buscarSessao(Integer.parseInt(c[2]));
                        atual.ingressos.add(new Ingresso(f, s, Integer.parseInt(c[3]), Double.parseDouble(c[4])));
                    }
                    case "L" -> atual.lanches.add(new ItemLanchonete(Produto.valueOf(c[1]),
                            Tamanho.valueOf(c[2]), Double.parseDouble(c[3])));
                    default -> throw l.erro("registro desconhecido: " + c[0]);
                }
            } catch (PersistenciaException e) {
                throw e;
            } catch (RuntimeException e) {
                throw l.erro(e.getMessage());
            }
        }
        if (atual != null)
            atual.restaurarEm(cinema);
    }

    /** Acumula uma compra enquanto suas linhas I/L são lidas. */
    private static final class CompraEmLeitura {
        final String[] c;
        final Usuario comprador;
        final List<Ingresso> ingressos = new ArrayList<>();
        final List<ItemLanchonete> lanches = new ArrayList<>();

        CompraEmLeitura(String[] c, Cinema cinema) {
            this.c = c;
            this.comprador = cinema.buscarUsuario(dec(c[2]));
        }

        void restaurarEm(Cinema cinema) {
            double valorBase = Double.parseDouble(c[9]);
            Pagamento p = FormaPagamento.valueOf(c[7]) == FormaPagamento.A_VISTA
                    ? new PagamentoAVista(valorBase)
                    : new PagamentoCartao(valorBase, Integer.parseInt(c[8]));
            cinema.restaurarCompra(Compra.restaurar(Integer.parseInt(c[1]), comprador,
                    LocalDateTime.parse(c[3]), StatusCompra.valueOf(c[4]), Double.parseDouble(c[5]),
                    Boolean.parseBoolean(c[6]), ingressos, lanches, p, Double.parseDouble(c[10])));
        }
    }

    // =====================================================================
    // Utilitários de arquivo
    // =====================================================================

    private record Linha(Path arquivo, int numero, String[] campos) {
        PersistenciaException erro(String motivo) {
            return new PersistenciaException("Arquivo " + arquivo.getFileName() + " corrompido na linha "
                    + numero + ": " + motivo, null);
        }
    }

    private List<Linha> ler(Path arquivo) {
        List<Linha> linhas = new ArrayList<>();
        if (!Files.exists(arquivo))
            return linhas;
        try {
            int n = 0;
            for (String s : Files.readAllLines(arquivo, StandardCharsets.UTF_8)) {
                n++;
                if (!s.isBlank())
                    linhas.add(new Linha(arquivo, n, s.split(";", -1)));
            }
        } catch (IOException e) {
            throw new PersistenciaException("Falha ao ler " + arquivo.getFileName() + ": " + e.getMessage(), e);
        }
        return linhas;
    }

    /** Escrita atômica: grava num .tmp e substitui o original. */
    private static void gravar(Path arquivo, List<String> linhas) throws IOException {
        Path tmp = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        Files.write(tmp, linhas, StandardCharsets.UTF_8);
        Files.move(tmp, arquivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String dec(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    private static String str(Object o) {
        return String.valueOf(o);
    }
}
