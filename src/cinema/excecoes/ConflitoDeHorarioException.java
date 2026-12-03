package cinema.excecoes;

/** Duas sessões na mesma sala física com horários sobrepostos. */
public class ConflitoDeHorarioException extends CinemaException {
    public ConflitoDeHorarioException(String mensagem) {
        super(mensagem);
    }
}
