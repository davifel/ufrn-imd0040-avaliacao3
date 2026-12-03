package cinema.excecoes;

/** Dado informado pelo usuário é inválido (tipo, faixa ou formato). */
public class DadosInvalidosException extends CinemaException {
    public DadosInvalidosException(String mensagem) {
        super(mensagem);
    }
}
