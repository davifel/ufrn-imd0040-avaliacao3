package cinema.dominio;

import cinema.enums.Genero;
import cinema.enums.StatusFilme;
import cinema.excecoes.DadosInvalidosException;
import cinema.excecoes.EntidadeNaoEncontradaException;
import cinema.excecoes.FilmeIndisponivelException;
import cinema.excecoes.SalaIncompativelException;
import cinema.excecoes.TransicaoInvalidaException;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Filme do catálogo, com suas sessões (salas + horário) e status de exibição. */
public class Filme {
    public static final int CLASSIFICACAO_MAXIMA = 18;

    private final int id;
    private String titulo;
    private Genero genero;
    private int classificacao; // idade indicativa
    private int duracao;       // minutos
    private StatusFilme status;
    private final List<Sala> sessoes = new ArrayList<>();

    public Filme(int id, String titulo, Genero genero, int classificacao, int duracao, StatusFilme status) {
        if (status == null)
            throw new DadosInvalidosException("Status é obrigatório.");
        this.id = id;
        setTitulo(titulo);
        if (genero == null)
            throw new DadosInvalidosException("Gênero é obrigatório.");
        this.genero = genero;
        setClassificacao(classificacao);
        setDuracao(duracao);
        this.status = status;
    }

    // --- sessões ---

    /** Regra: filme finalizado não recebe sessões; o tipo de sala decide se aceita o gênero. */
    public void adicionarSessao(Sala sala) {
        if (status == StatusFilme.FINALIZADO)
            throw new FilmeIndisponivelException("\"" + titulo + "\" está finalizado e não recebe novas sessões.");
        restaurarSessao(sala);
    }

    /** Usado pela persistência: ignora o status, mas mantém a compatibilidade sala × gênero. */
    public void restaurarSessao(Sala sala) {
        if (!sala.aceita(genero))
            throw new SalaIncompativelException("Sala " + sala.getTipo() + " não aceita filmes de "
                    + genero + " (somente gêneros intensos).");
        sessoes.add(sala);
    }

    public void removerSessao(Sala sala) {
        sessoes.remove(sala);
    }

    public Sala buscarSessao(int idSala) {
        return sessoes.stream().filter(s -> s.getId() == idSala).findFirst()
                .orElseThrow(() -> new EntidadeNaoEncontradaException(
                        "Sessão #" + idSala + " não encontrada para \"" + titulo + "\"."));
    }

    public boolean temSessaoEmAndamento(LocalTime agora) {
        return sessoes.stream().anyMatch(s -> s.emAndamento(agora, duracao));
    }

    public boolean temIngressosVendidos() {
        return sessoes.stream().anyMatch(s -> s.ingressosVendidos() > 0);
    }

    // --- regras de estado ---

    /** Regra: só filmes em exibição vendem ingressos. */
    public void exigirVendaPermitida() {
        if (status != StatusFilme.EXIBICAO)
            throw new FilmeIndisponivelException("\"" + titulo + "\" não está em exibição (" + status + ").");
    }

    /** Regra: o status só avança (PREVENDA → EXIBICAO → FINALIZADO). */
    public void alterarStatus(StatusFilme novo) {
        if (novo == status)
            return;
        if (!status.podeMudarPara(novo))
            throw new TransicaoInvalidaException("Não é possível mudar \"" + titulo + "\" de "
                    + status + " para " + novo + ".");
        status = novo;
    }

    public boolean isIntenso() {
        return genero.isIntenso();
    }

    // --- acesso ---

    public int getId() { return id; }
    public String getTitulo() { return titulo; }
    public Genero getGenero() { return genero; }
    public int getClassificacao() { return classificacao; }
    public int getDuracao() { return duracao; }
    public StatusFilme getStatus() { return status; }
    public List<Sala> getSessoes() { return Collections.unmodifiableList(sessoes); }

    public void setTitulo(String titulo) {
        if (titulo == null || titulo.isBlank())
            throw new DadosInvalidosException("Título é obrigatório.");
        this.titulo = titulo.trim();
    }

    /** Regra: trocar o gênero não pode deixar uma sessão incompatível (ex.: D-BOX). */
    public void setGenero(Genero novo) {
        if (novo == null)
            throw new DadosInvalidosException("Gênero é obrigatório.");
        for (Sala s : sessoes)
            if (!s.aceita(novo))
                throw new SalaIncompativelException("Remova a sessão " + s.getTipo() + " #" + s.getId()
                        + " antes de mudar para " + novo + " (não intenso).");
        this.genero = novo;
    }

    public void setClassificacao(int classificacao) {
        if (classificacao < 0 || classificacao > CLASSIFICACAO_MAXIMA)
            throw new DadosInvalidosException("Classificação deve estar entre 0 e " + CLASSIFICACAO_MAXIMA + ".");
        this.classificacao = classificacao;
    }

    public void setDuracao(int duracao) {
        if (duracao <= 0)
            throw new DadosInvalidosException("Duração deve ser positiva.");
        this.duracao = duracao;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(String.format(
                "Filme #%d: %s | %s | %s | %d min | %s | %s",
                id, titulo, genero, classificacao == 0 ? "Livre" : classificacao + " anos",
                duracao, isIntenso() ? "intenso" : "leve", status));
        if (sessoes.isEmpty())
            sb.append("\n   (sem sessões cadastradas)");
        for (Sala s : sessoes)
            sb.append("\n   ").append(s);
        return sb.toString();
    }
}
