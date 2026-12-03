package cinema.excecoes;

/** Mudança de estado não permitida (compra ou status do filme). */
public class TransicaoInvalidaException extends CinemaException {
    public TransicaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
