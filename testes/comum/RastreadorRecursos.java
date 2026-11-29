import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Envolve Connection, Statement e ResultSet em proxies que contam quantos
 * recursos foram abertos e quantos foram fechados. Usado para verificar se o
 * código testado libera os recursos JDBC.
 */
public final class RastreadorRecursos {

    private final AtomicInteger abertos = new AtomicInteger();
    private final AtomicInteger fechados = new AtomicInteger();

    public Connection rastrear(Connection conexao) {
        return envolver(conexao, Connection.class);
    }

    public int abertos() {
        return abertos.get();
    }

    public int fechados() {
        return fechados.get();
    }

    public int naoFechados() {
        return abertos.get() - fechados.get();
    }

    public void zerar() {
        abertos.set(0);
        fechados.set(0);
    }

    @SuppressWarnings("unchecked")
    private <T> T envolver(T alvo, Class<T> tipo) {
        abertos.incrementAndGet();
        InvocationHandler handler = (proxy, metodo, args) -> {
            if (metodo.getName().equals("close") && !estaFechado(alvo)) {
                fechados.incrementAndGet();
            }
            Object retorno;
            try {
                retorno = metodo.invoke(alvo, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
            // Statements e ResultSets criados a partir de um recurso rastreado também são rastreados
            if (retorno instanceof ResultSet rs) {
                return envolver(rs, ResultSet.class);
            }
            if (retorno instanceof Statement st && !(retorno instanceof java.sql.PreparedStatement)) {
                return envolver(st, Statement.class);
            }
            if (retorno instanceof java.sql.PreparedStatement ps) {
                return envolver(ps, java.sql.PreparedStatement.class);
            }
            return retorno;
        };
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, handler);
    }

    private static boolean estaFechado(Object alvo) {
        try {
            if (alvo instanceof Connection c) {
                return c.isClosed();
            }
            if (alvo instanceof Statement s) {
                return s.isClosed();
            }
            if (alvo instanceof ResultSet r) {
                return r.isClosed();
            }
        } catch (Exception ignorada) {
            // Só ocorre em recurso já inválido; tratado como fechado.
            return true;
        }
        return false;
    }
}
