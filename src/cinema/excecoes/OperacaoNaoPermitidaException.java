package cinema.excecoes;

/** Violação genérica de regra de negócio (ex.: e-mail duplicado, estorno fora do prazo). */
public class OperacaoNaoPermitidaException extends CinemaException {
    public OperacaoNaoPermitidaException(String mensagem) {
        super(mensagem);
    }
}
