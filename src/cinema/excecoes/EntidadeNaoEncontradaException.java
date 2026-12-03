package cinema.excecoes;

/** Filme, sessão, usuário, combo ou compra não encontrado. */
public class EntidadeNaoEncontradaException extends CinemaException {
    public EntidadeNaoEncontradaException(String mensagem) {
        super(mensagem);
    }
}
