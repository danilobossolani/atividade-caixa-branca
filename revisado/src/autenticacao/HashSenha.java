package autenticacao;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Geração e verificação de hash de senha com PBKDF2-HMAC-SHA256.
 *
 * <p>O original comparava a senha em texto puro dentro do SQL, o que exige
 * guardar a senha sem proteção no banco. Aqui o banco guarda apenas o hash e
 * o salt, e a comparação acontece na aplicação.</p>
 *
 * @author Danilo Bossolani
 * @version 1.0
 */
public final class HashSenha {

    /** Algoritmo disponível na própria JDK, sem dependência externa. */
    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    /** Número de iterações recomendado pela OWASP para PBKDF2-HMAC-SHA256. */
    private static final int ITERACOES = 600_000;
    /** Tamanho do hash gerado, em bits. */
    private static final int TAMANHO_BITS = 256;
    /** Tamanho do salt, em bytes. */
    private static final int TAMANHO_SALT = 16;

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private HashSenha() {
    }

    /**
     * Gera um salt aleatório.
     *
     * @return salt codificado em Base64
     */
    public static String gerarSalt() {
        byte[] salt = new byte[TAMANHO_SALT];
        ALEATORIO.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Calcula o hash da senha com o salt informado.
     *
     * @param senha senha em texto
     * @param salt  salt em Base64
     * @return hash em Base64
     */
    public static String gerarHash(String senha, String salt) {
        return Base64.getEncoder().encodeToString(calcular(senha, Base64.getDecoder().decode(salt)));
    }

    /**
     * Verifica se a senha corresponde ao hash armazenado.
     *
     * <p>A comparação usa {@link MessageDigest#isEqual}, que leva o mesmo tempo
     * independentemente de onde os valores diferem.</p>
     *
     * @param senha         senha informada no login
     * @param salt          salt armazenado, em Base64
     * @param hashArmazenado hash armazenado, em Base64
     * @return {@code true} se a senha estiver correta
     */
    public static boolean confere(String senha, String salt, String hashArmazenado) {
        byte[] esperado = Base64.getDecoder().decode(hashArmazenado);
        byte[] calculado = calcular(senha, Base64.getDecoder().decode(salt));
        return MessageDigest.isEqual(esperado, calculado);
    }

    private static byte[] calcular(String senha, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), salt, ITERACOES, TAMANHO_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            // Só ocorre se a JDK não tiver o algoritmo; não é uma condição recuperável.
            throw new IllegalStateException("Algoritmo de hash indisponível: " + ALGORITMO, e);
        } finally {
            spec.clearPassword();
        }
    }
}
