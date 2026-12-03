package cinema.excecoes;

/** Falha ao ler ou gravar os arquivos de dados. */
public class PersistenciaException extends CinemaException {
    public PersistenciaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
