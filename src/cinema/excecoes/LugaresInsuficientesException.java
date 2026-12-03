package cinema.excecoes;

/** Sessão não tem assentos livres suficientes para a quantidade pedida. */
public class LugaresInsuficientesException extends CinemaException {
    public LugaresInsuficientesException(String mensagem) {
        super(mensagem);
    }
}
