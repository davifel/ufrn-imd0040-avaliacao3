package cinema.dominio;

import cinema.excecoes.DadosInvalidosException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Senha guardada como hash SHA-256 com salt aleatório — nunca em texto puro.
 * Substitui o antigo "cofre" estático Senhas, que mantinha as senhas em claro.
 */
public final class Credencial {
    public static final int TAMANHO_MINIMO_SENHA = 4;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final String salt;
    private final String hash;

    private Credencial(String salt, String hash) {
        this.salt = salt;
        this.hash = hash;
    }

    /** Cria a credencial a partir da senha digitada. */
    public static Credencial criar(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA)
            throw new DadosInvalidosException(
                    "A senha deve ter ao menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        byte[] bytes = new byte[16];
        ALEATORIO.nextBytes(bytes);
        String salt = Base64.getEncoder().encodeToString(bytes);
        return new Credencial(salt, calcularHash(salt, senha));
    }

    /** Reconstrói a credencial lida do arquivo. */
    public static Credencial restaurar(String salt, String hash) {
        return new Credencial(salt, hash);
    }

    public boolean confere(String senha) {
        return senha != null && MessageDigest.isEqual(
                hash.getBytes(StandardCharsets.UTF_8),
                calcularHash(salt, senha).getBytes(StandardCharsets.UTF_8));
    }

    private static String calcularHash(String salt, String senha) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest((salt + ":" + senha).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível na JVM.", e);
        }
    }

    public String getSalt() { return salt; }
    public String getHash() { return hash; }
}
