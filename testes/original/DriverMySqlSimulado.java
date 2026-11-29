import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Driver JDBC de teste que responde à URL fixa do código legado
 * ({@code jdbc:mysql://localhost:3306/loja...}) e repassa a conexão para um
 * banco H2 em memória no modo de compatibilidade MySQL.
 *
 * <p>Assim o código original é executado sem nenhuma alteração, contra um
 * motor SQL real, sem precisar de um servidor MySQL instalado.</p>
 */
public final class DriverMySqlSimulado implements Driver {

    private static final String PREFIXO_LEGADO = "jdbc:mysql://localhost:3306/loja";
    private static final String URL_H2 = "jdbc:h2:mem:loja;MODE=MySQL;DB_CLOSE_DELAY=-1";

    private final RastreadorRecursos rastreador;

    public DriverMySqlSimulado(RastreadorRecursos rastreador) {
        this.rastreador = rastreador;
    }

    /** URL do banco H2 usado por trás do driver, para preparar os dados de teste. */
    public static String urlH2() {
        return URL_H2;
    }

    public void registrar() throws SQLException {
        DriverManager.registerDriver(this);
    }

    /** Remove o driver, fazendo o DriverManager falhar com "No suitable driver". */
    public void remover() throws SQLException {
        DriverManager.deregisterDriver(this);
    }

    @Override
    public Connection connect(String url, Properties info) throws SQLException {
        if (!acceptsURL(url)) {
            return null;
        }
        return rastreador.rastrear(DriverManager.getConnection(URL_H2, "sa", ""));
    }

    @Override
    public boolean acceptsURL(String url) {
        return url != null && url.startsWith(PREFIXO_LEGADO);
    }

    @Override
    public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) {
        return new DriverPropertyInfo[0];
    }

    @Override
    public int getMajorVersion() {
        return 1;
    }

    @Override
    public int getMinorVersion() {
        return 0;
    }

    @Override
    public boolean jdbcCompliant() {
        return false;
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        throw new SQLFeatureNotSupportedException();
    }
}
