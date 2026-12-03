package cinema.dominio;

import cinema.enums.Genero;
import cinema.enums.TipoSala;
import cinema.excecoes.DadosInvalidosException;
import cinema.excecoes.LugaresInsuficientesException;

import java.time.LocalTime;

/** Sessão de um filme em uma sala física. */
public final class Sala {
    public static final double PRECO_BASE = 20.0;
    public static final double ADICIONAL_3D = 5.0;
    /** Intervalo mínimo entre sessões na mesma sala física (limpeza). */
    public static final int MINUTOS_LIMPEZA = 15;

    private final int id;
    private final int numero;
    private final int lugaresMax;
    private int lugares; // assentos livres
    private final LocalTime horario;
    private final boolean tresD;

    private final TipoSala tipo;
    private final boolean comAtendimento;

    public Sala(int id, int numero, int capacidade, LocalTime horario, boolean tresD,
                TipoSala tipo, boolean comAtendimento) {
        this(id, numero, capacidade, capacidade, horario, tresD, tipo, comAtendimento);
    }

    public Sala(int id, int numero, int lugaresMax, int lugares, LocalTime horario, boolean tresD,
                TipoSala tipo, boolean comAtendimento) {
        if (tipo == null || (comAtendimento && tipo != TipoSala.VIP))
            throw new DadosInvalidosException("Tipo de sala ou atendimento inválido.");
        if (numero <= 0)
            throw new DadosInvalidosException("Número da sala deve ser positivo.");
        if (lugaresMax <= 0)
            throw new DadosInvalidosException("Capacidade deve ser positiva.");
        if (lugares < 0 || lugares > lugaresMax)
            throw new DadosInvalidosException("Lugares disponíveis inválidos.");
        if (horario == null)
            throw new DadosInvalidosException("Horário é obrigatório.");
        this.id = id;
        this.numero = numero;
        this.lugaresMax = lugaresMax;
        this.lugares = lugares;
        this.horario = horario;
        this.tresD = tresD;
        this.tipo = tipo;
        this.comAtendimento = comAtendimento;
    }

    public TipoSala getTipo() {
        return tipo;
    }

    public boolean isComAtendimento() {
        return comAtendimento;
    }

    public boolean isMatine() {
        return tipo == TipoSala.NORMAL && horario.isBefore(LocalTime.of(17, 0));
    }

    public double precoIngresso() {
        double base = PRECO_BASE + (tresD ? ADICIONAL_3D : 0);
        return tipo.calcularPreco(base, isMatine(), comAtendimento);
    }

    public boolean elegivelOfertaCombo() {
        return tipo != TipoSala.NORMAL;
    }

    public boolean aceita(Genero genero) {
        return tipo != TipoSala.DBOX || (genero != null && genero.isIntenso());
    }

    public String atendimento() {
        return comAtendimento ? "Atendimento na poltrona disponível na sala " + numero + "."
                : "Sala " + numero + " sem atendimento na poltrona.";
    }

    // --- assentos ---

    public void reservar(int qtd) {
        if (qtd <= 0)
            throw new DadosInvalidosException("Quantidade de ingressos deve ser positiva.");
        if (qtd > lugares)
            throw new LugaresInsuficientesException("Sala " + numero + " às " + horario + " tem apenas "
                    + lugares + " lugar(es) livre(s); pedido: " + qtd + ".");
        lugares -= qtd;
    }

    public void liberar(int qtd) {
        lugares = Math.min(lugaresMax, lugares + Math.max(0, qtd));
    }

    public int ingressosVendidos() {
        return lugaresMax - lugares;
    }

    public double ocupacao() {
        return (double) ingressosVendidos() / lugaresMax;
    }

    // --- horários (sessões diárias, em minutos do dia) ---

    private int inicio() {
        return horario.getHour() * 60 + horario.getMinute();
    }

    private static int minutos(LocalTime t) {
        return t.getHour() * 60 + t.getMinute();
    }

    public boolean emAndamento(LocalTime agora, int duracaoFilme) {
        int a = minutos(agora), i = inicio(), f = i + duracaoFilme;
        return (a >= i && a < f) || (f > 24 * 60 && a < f - 24 * 60);
    }

    /** Minutos até o início da sessão hoje (negativo se já começou). */
    public int minutosAteInicio(LocalTime agora) {
        return inicio() - minutos(agora);
    }

    /** Regra: duas sessões na mesma sala física não podem se sobrepor (incluindo a limpeza). */
    public boolean conflitaCom(Sala outra, int minhaDuracao, int duracaoOutra) {
        if (outra == this || outra.numero != numero)
            return false;
        int ini1 = inicio(), fim1 = ini1 + minhaDuracao + MINUTOS_LIMPEZA;
        int ini2 = outra.inicio(), fim2 = ini2 + duracaoOutra + MINUTOS_LIMPEZA;
        return ini1 < fim2 && ini2 < fim1;
    }

    // --- acesso ---

    public int getId() { return id; }
    public int getNumero() { return numero; }
    public int getLugares() { return lugares; }
    public int getLugaresMax() { return lugaresMax; }
    public LocalTime getHorario() { return horario; }
    public boolean isTresD() { return tresD; }

    private String detalhe() {
        if (isMatine())
            return " (matinê)";
        return comAtendimento ? " c/ atendimento" : "";
    }

    @Override
    public String toString() {
        return String.format("[Sessão #%d | sala %d | %s%s | %s | %s | %d/%d livres | R$ %.2f]",
                id, numero, getTipo(), detalhe(), horario, tresD ? "3D" : "2D",
                lugares, lugaresMax, precoIngresso());
    }
}
