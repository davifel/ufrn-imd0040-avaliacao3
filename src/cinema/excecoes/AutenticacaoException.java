package cinema.excecoes;

/** E-mail ou senha incorretos no login. */
public class AutenticacaoException extends CinemaException {
    public AutenticacaoException(String mensagem) {
        super(mensagem);
    }
}
