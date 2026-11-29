package autenticacao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Responsável por fornecer conexões com o banco de dados.
 *
 * <p>Separar essa responsabilidade da classe de autenticação permite trocar
 * a origem da conexão nos testes (banco em memória ou dublê que simula
 * falhas) sem alterar a regra de negócio.</p>
 *
 * @author Danilo Bossolani
 * @version 1.0
 */
@FunctionalInterface
public interface FabricaConexao {

    /**
     * Abre uma nova conexão. Quem chama é responsável por fechá-la.
     *
     * @return conexão aberta
     * @throws SQLException se não for possível conectar
     */
    Connection abrir() throws SQLException;

    /**
     * Cria uma fábrica que usa o {@link DriverManager} com os dados da configuração.
     *
     * @param config URL, usuário e senha do banco
     * @return fábrica de conexões
     */
    static FabricaConexao viaDriverManager(ConfiguracaoBanco config) {
        return () -> DriverManager.getConnection(config.url(), config.usuario(), config.senha());
    }
}
