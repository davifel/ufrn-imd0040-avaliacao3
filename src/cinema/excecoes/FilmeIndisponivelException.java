package cinema.excecoes;

/** Filme não está em exibição (não vende ingressos) ou já foi finalizado. */
public class FilmeIndisponivelException extends CinemaException {
    public FilmeIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
