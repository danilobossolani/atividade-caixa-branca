package autenticacao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Autenticação de usuários em banco relacional via JDBC.
 *
 * <p>Versão revisada de {@code AutenticacaoLegada}. Principais mudanças:</p>
 * <ul>
 *     <li>consulta parametrizada ({@link PreparedStatement}) no lugar de SQL
 *     concatenado, eliminando SQL injection;</li>
 *     <li>senha verificada por hash ({@link HashSenha}), sem trafegar nem
 *     comparar senha em texto puro no SQL;</li>
 *     <li>credenciais do banco fora do código ({@link ConfiguracaoBanco});</li>
 *     <li>falhas de banco viram {@link FalhaAcessoBancoException} em vez de
 *     serem ignoradas;</li>
 *     <li>Connection, PreparedStatement e ResultSet fechados com
 *     try-with-resources;</li>
 *     <li>estado da última tentativa reiniciado a cada chamada.</li>
 * </ul>
 *
 * <p>Esquema esperado da tabela:</p>
 * <pre>
 * usuarios(usuario VARCHAR PK, nome VARCHAR, senha_hash VARCHAR, senha_salt VARCHAR)
 * </pre>
 *
 * <p>A classe guarda estado da última tentativa e não é segura para uso
 * simultâneo por várias threads; use uma instância por sessão.</p>
 *
 * @author Danilo Bossolani
 * @version 2.0
 */
public class Autenticacao {

    /** Busca apenas pelo login; a senha é conferida na aplicação. */
    private static final String SQL_BUSCA_USUARIO =
            "SELECT nome, senha_hash, senha_salt FROM usuarios WHERE usuario = ?";

    /** Origem das conexões (real ou dublê de teste). */
    private final FabricaConexao fabricaConexao;

    /** Nome do usuário autenticado na última tentativa, ou vazio se ela falhou. */
    private String ultimoUsuario = "";

    /** Resultado da última tentativa de autenticação. */
    private boolean autenticado = false;

    /**
     * Cria o serviço usando a configuração das variáveis de ambiente.
     *
     * @throws IllegalStateException se alguma variável estiver ausente
     */
    public Autenticacao() {
        this(FabricaConexao.viaDriverManager(ConfiguracaoBanco.doAmbiente()));
    }

    /**
     * Cria o serviço com uma fábrica de conexões específica.
     *
     * @param fabricaConexao origem das conexões
     */
    public Autenticacao(FabricaConexao fabricaConexao) {
        this.fabricaConexao = Objects.requireNonNull(fabricaConexao, "fabricaConexao");
    }

    /**
     * Abre uma conexão com o banco. Quem chama deve fechá-la.
     *
     * @return conexão aberta, nunca {@code null}
     * @throws FalhaAcessoBancoException se não for possível conectar
     */
    public Connection abrirConexao() {
        try {
            return fabricaConexao.abrir();
        } catch (SQLException e) {
            throw new FalhaAcessoBancoException("Não foi possível abrir a conexão com o banco de dados.", e);
        }
    }

    /**
     * Verifica se usuário e senha correspondem a um cadastro.
     *
     * @param usuario login informado
     * @param senha   senha informada
     * @return {@code true} se as credenciais forem válidas; {@code false} se o
     *         usuário não existir ou a senha estiver errada
     * @throws IllegalArgumentException  se usuário ou senha forem nulos ou vazios
     * @throws FalhaAcessoBancoException se o banco não puder ser consultado
     */
    public boolean autenticar(String usuario, String senha) {
        validarEntrada(usuario, senha);

        // Reinicia o estado: o resultado de uma tentativa não pode vazar para a próxima
        autenticado = false;
        ultimoUsuario = "";

        try (Connection conexao = abrirConexao();
             PreparedStatement comando = conexao.prepareStatement(SQL_BUSCA_USUARIO)) {

            comando.setString(1, usuario);

            try (ResultSet resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    return false; // usuário não cadastrado
                }
                String hash = resultado.getString("senha_hash");
                String salt = resultado.getString("senha_salt");
                if (!HashSenha.confere(senha, salt, hash)) {
                    return false; // senha incorreta
                }
                ultimoUsuario = resultado.getString("nome");
                autenticado = true;
                return true;
            }
        } catch (SQLException e) {
            throw new FalhaAcessoBancoException("Erro ao consultar o usuário no banco de dados.", e);
        }
    }

    /**
     * @return nome do usuário autenticado na última tentativa, ou texto vazio
     *         se a última tentativa falhou
     */
    public String getUltimoUsuario() {
        return ultimoUsuario;
    }

    /**
     * @return resultado da última tentativa de autenticação
     */
    public boolean isAutenticado() {
        return autenticado;
    }

    /**
     * Rejeita entradas que não podem ser credenciais válidas, sem consultar o banco.
     */
    private static void validarEntrada(String usuario, String senha) {
        if (usuario == null || usuario.isBlank() || senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("Usuário e senha são obrigatórios.");
        }
    }
}
