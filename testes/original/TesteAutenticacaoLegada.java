import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

/**
 * Testes executados sobre o código original, sem alterações.
 *
 * <p>Os casos usam a mesma numeração da matriz de testes do README. Os testes
 * que falham aqui são intencionais: eles demonstram os defeitos do legado e
 * passam na versão revisada.</p>
 */
@TestMethodOrder(MethodOrderer.DisplayName.class)
class TesteAutenticacaoLegada {

    private final RastreadorRecursos rastreador = new RastreadorRecursos();
    private final DriverMySqlSimulado driver = new DriverMySqlSimulado(rastreador);
    private AutenticacaoLegada legado;

    @BeforeEach
    void prepararBanco() throws SQLException {
        try (Connection c = DriverManager.getConnection(DriverMySqlSimulado.urlH2(), "sa", "");
             Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS usuarios");
            st.execute("CREATE TABLE usuarios (usuario VARCHAR(50) PRIMARY KEY, "
                    + "senha VARCHAR(100) NOT NULL, nome VARCHAR(100) NOT NULL)");
            st.execute("INSERT INTO usuarios VALUES ('ana', 'senha123', 'Ana Souza')");
            st.execute("INSERT INTO usuarios VALUES ('o''neil', 'abc@2026', 'Pedro O''Neil')");
        }
        driver.registrar();
        rastreador.zerar();
        legado = new AutenticacaoLegada();
    }

    @AfterEach
    void removerDriver() throws SQLException {
        driver.remover();
    }

    // ---------- abrirConexao() ----------

    @Test
    @DisplayName("CT01 - abrirConexao com banco disponível retorna conexão válida")
    void ct01() throws SQLException {
        Connection conexao = legado.abrirConexao();
        assertNotNull(conexao);
        assertFalse(conexao.isClosed());
        conexao.close();
    }

    @Test
    @DisplayName("CT02 - abrirConexao com banco indisponível deve sinalizar a falha")
    void ct02() throws SQLException {
        driver.remover(); // DriverManager passa a lançar SQLException "No suitable driver"
        assertThrows(RuntimeException.class, legado::abrirConexao,
                "abrirConexao() engoliu a SQLException e retornou null");
    }

    // ---------- autenticar() ----------

    @Test
    @DisplayName("CT03 - autenticar com credenciais válidas")
    void ct03() {
        assertTrue(legado.autenticar("ana", "senha123"));
        assertEquals("Ana Souza", legado.getUltimoUsuario());
    }

    @Test
    @DisplayName("CT04 - autenticar com senha incorreta")
    void ct04() {
        assertFalse(legado.autenticar("ana", "errada"));
    }

    @Test
    @DisplayName("CT05 - autenticar com usuário inexistente")
    void ct05() {
        assertFalse(legado.autenticar("carlos", "senha123"));
    }

    @Test
    @DisplayName("CT06 - senha incorreta após login válido na mesma instância")
    void ct06() {
        assertTrue(legado.autenticar("ana", "senha123"));
        assertFalse(legado.autenticar("ana", "errada"),
                "o atributo 'autenticado' não é reiniciado e continua true");
    }

    @Test
    @DisplayName("CT07 - SQL injection no campo usuário (comentário --)")
    void ct07() {
        assertFalse(legado.autenticar("ana' -- ", "qualquer"),
                "a consulta concatenada ignorou a verificação de senha");
    }

    @Test
    @DisplayName("CT08 - SQL injection no campo senha (' OR '1'='1)")
    void ct08() {
        assertFalse(legado.autenticar("ana", "' OR '1'='1"),
                "a condição OR sempre verdadeira autenticou sem a senha correta");
    }

    @Test
    @DisplayName("CT09 - usuário legítimo com apóstrofo no login")
    void ct09() {
        assertTrue(legado.autenticar("o'neil", "abc@2026"),
                "o apóstrofo quebrou o SQL e a SQLException foi engolida");
    }

    @Test
    @DisplayName("CT10 - autenticar com banco indisponível deve sinalizar a falha")
    void ct10() throws SQLException {
        driver.remover();
        assertThrows(RuntimeException.class, () -> legado.autenticar("ana", "senha123"),
                "a NullPointerException em conexao.createStatement() foi engolida e o método retornou false");
    }

    @Test
    @DisplayName("CT11 - usuário e senha vazios devem ser rejeitados antes da consulta")
    void ct11() {
        assertThrows(IllegalArgumentException.class, () -> legado.autenticar("", ""),
                "não há validação de entrada; a consulta foi enviada ao banco");
    }

    @Test
    @DisplayName("CT12 - usuário nulo deve ser rejeitado")
    void ct12() {
        assertThrows(IllegalArgumentException.class, () -> legado.autenticar(null, "senha123"),
                "null foi concatenado como o texto 'null' na consulta");
    }

    @Test
    @DisplayName("CT13 - recursos JDBC fechados após autenticar")
    void ct13() {
        legado.autenticar("ana", "senha123");
        assertEquals(0, rastreador.naoFechados(),
                "Connection, Statement e ResultSet ficaram abertos");
    }

    @Test
    @DisplayName("CT14 - tentativa falha não mantém o nome do usuário anterior")
    void ct14() {
        legado.autenticar("ana", "senha123");
        legado.autenticar("carlos", "errada");
        assertEquals("", legado.getUltimoUsuario(),
                "getUltimoUsuario() ainda devolve o nome da sessão anterior");
    }
}
