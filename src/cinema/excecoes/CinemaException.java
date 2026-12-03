package cinema.excecoes;

/**
 * Exceção base de todos os erros de negócio da aplicação.
 *
 * Todas as demais exceções do domínio herdam desta, para que a camada de
 * interface (menu) possa tratar qualquer violação de regra num único ponto.
 */
public class CinemaException extends RuntimeException {
    public CinemaException(String mensagem) {
        super(mensagem);
    }

    public CinemaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
