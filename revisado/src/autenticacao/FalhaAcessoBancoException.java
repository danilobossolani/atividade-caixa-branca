package autenticacao;

/**
 * Indica que a autenticação não pôde ser concluída por falha de
 * infraestrutura (banco indisponível, erro de SQL, conexão perdida).
 *
 * <p>Separa "credenciais inválidas" (retorno {@code false}) de "não foi
 * possível verificar" (esta exceção). No código original os dois casos
 * resultavam no mesmo {@code false}.</p>
 *
 * @author Danilo Bossolani
 * @version 1.0
 */
public class FalhaAcessoBancoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param mensagem descrição da falha
     * @param causa    exceção original do JDBC
     */
    public FalhaAcessoBancoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
