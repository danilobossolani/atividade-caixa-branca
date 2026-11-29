package autenticacao;

import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Dados de acesso ao banco, lidos fora do código-fonte.
 *
 * <p>No original, usuário {@code root} e senha {@code 123} estavam escritos
 * na URL. Aqui os valores vêm de variáveis de ambiente:</p>
 * <ul>
 *     <li>{@code AUTH_DB_URL} — ex.: {@code jdbc:mysql://localhost:3306/loja}</li>
 *     <li>{@code AUTH_DB_USUARIO} — usuário com permissão apenas de leitura na tabela</li>
 *     <li>{@code AUTH_DB_SENHA}</li>
 * </ul>
 *
 * @param url     URL JDBC do banco
 * @param usuario usuário do banco
 * @param senha   senha do usuário do banco
 * @author Danilo Bossolani
 * @version 1.0
 */
public record ConfiguracaoBanco(String url, String usuario, String senha) {

    /** Nome da variável de ambiente com a URL JDBC. */
    public static final String VAR_URL = "AUTH_DB_URL";
    /** Nome da variável de ambiente com o usuário do banco. */
    public static final String VAR_USUARIO = "AUTH_DB_USUARIO";
    /** Nome da variável de ambiente com a senha do banco. */
    public static final String VAR_SENHA = "AUTH_DB_SENHA";

    /**
     * Valida os campos obrigatórios.
     *
     * @param url     URL JDBC do banco
     * @param usuario usuário do banco
     * @param senha   senha do usuário do banco
     */
    public ConfiguracaoBanco {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(usuario, "usuario");
        Objects.requireNonNull(senha, "senha");
    }

    /**
     * Lê a configuração das variáveis de ambiente do sistema.
     *
     * @return configuração preenchida
     * @throws IllegalStateException se alguma variável estiver ausente
     */
    public static ConfiguracaoBanco doAmbiente() {
        return doAmbiente(System::getenv);
    }

    /**
     * Lê a configuração a partir de uma função de consulta. Usado nos testes
     * para simular variáveis de ambiente.
     *
     * @param leitor função que devolve o valor de uma variável ou {@code null}
     * @return configuração preenchida
     * @throws IllegalStateException se alguma variável estiver ausente ou vazia
     */
    public static ConfiguracaoBanco doAmbiente(UnaryOperator<String> leitor) {
        return new ConfiguracaoBanco(
                obrigatoria(leitor, VAR_URL),
                obrigatoria(leitor, VAR_USUARIO),
                obrigatoria(leitor, VAR_SENHA));
    }

    private static String obrigatoria(UnaryOperator<String> leitor, String nome) {
        String valor = leitor.apply(nome);
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("Variável de ambiente não definida: " + nome);
        }
        return valor;
    }

    /** Evita que a senha apareça em logs caso o objeto seja impresso. */
    @Override
    public String toString() {
        return "ConfiguracaoBanco[url=" + url + ", usuario=" + usuario + ", senha=****]";
    }
}
