import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import autenticacao.Autenticacao;
import autenticacao.ConfiguracaoBanco;
import autenticacao.FabricaConexao;
import autenticacao.FalhaAcessoBancoException;
import autenticacao.HashSenha;

/**
 * Testes da versão revisada.
 *
 * <p>CT01 a CT14 repetem os casos aplicados ao original, com o mesmo
 * resultado esperado. CT15 a CT17 cobrem partes que só existem na versão
 * revisada.</p>
 */
@TestMethodOrder(MethodOrderer.DisplayName.class)
class TesteAutenticacao {

    private static final String URL_H2 = "jdbc:h2:mem:loja_revisado;MODE=MySQL;DB_CLOSE_DELAY=-1";

    /** Dublê de teste: simula banco fora do ar. */
    private static final FabricaConexao BANCO_INDISPONIVEL = () -> {
        throw new SQLException("Connection refused (simulado)");
    };

    private static String saltAna;
    private static String hashAna;
    private static String saltOneil;
    private static String hashOneil;

    private final RastreadorRecursos rastreador = new RastreadorRecursos();
    private Autenticacao servico;

    @BeforeAll
    static void calcularHashes() {
        // Calculado uma vez: PBKDF2 com 600 mil iterações é lento de propósito
        saltAna = HashSenha.gerarSalt();
        hashAna = HashSenha.gerarHash("senha123", saltAna);
        saltOneil = HashSenha.gerarSalt();
        hashOneil = HashSenha.gerarHash("abc@2026", saltOneil);
    }

    @BeforeEach
    void prepararBanco() throws SQLException {
        try (Connection c = DriverManager.getConnection(URL_H2, "sa", "");
             Statement st = c.createStatement()) {
            st.execute("DROP TABLE IF EXISTS usuarios");
            st.execute("CREATE TABLE usuarios (usuario VARCHAR(50) PRIMARY KEY, nome VARCHAR(100) NOT NULL, "
                    + "senha_hash VARCHAR(64) NOT NULL, senha_salt VARCHAR(32) NOT NULL)");
            st.execute("INSERT INTO usuarios VALUES ('ana', 'Ana Souza', '" + hashAna + "', '" + saltAna + "')");
            st.execute("INSERT INTO usuarios VALUES ('o''neil', 'Pedro O''Neil', '" + hashOneil + "', '"
                    + saltOneil + "')");
        }
        rastreador.zerar();
        servico = new Autenticacao(() -> rastreador.rastrear(DriverManager.getConnection(URL_H2, "sa", "")));
    }

    // ---------- abrirConexao() ----------

    @Test
    @DisplayName("CT01 - abrirConexao com banco disponível retorna conexão válida")
    void ct01() throws SQLException {
        try (Connection conexao = servico.abrirConexao()) {
            assertNotNull(conexao);
            assertFalse(conexao.isClosed());
        }
    }

    @Test
    @DisplayName("CT02 - abrirConexao com banco indisponível deve sinalizar a falha")
    void ct02() {
        Autenticacao semBanco = new Autenticacao(BANCO_INDISPONIVEL);
        FalhaAcessoBancoException erro = assertThrows(FalhaAcessoBancoException.class, semBanco::abrirConexao);
        assertInstanceOf(SQLException.class, erro.getCause(), "a causa original deve ser preservada");
    }

    // ---------- autenticar() ----------

    @Test
    @DisplayName("CT03 - autenticar com credenciais válidas")
    void ct03() {
        assertTrue(servico.autenticar("ana", "senha123"));
        assertEquals("Ana Souza", servico.getUltimoUsuario());
    }

    @Test
    @DisplayName("CT04 - autenticar com senha incorreta")
    void ct04() {
        assertFalse(servico.autenticar("ana", "errada"));
    }

    @Test
    @DisplayName("CT05 - autenticar com usuário inexistente")
    void ct05() {
        assertFalse(servico.autenticar("carlos", "senha123"));
    }

    @Test
    @DisplayName("CT06 - senha incorreta após login válido na mesma instância")
    void ct06() {
        assertTrue(servico.autenticar("ana", "senha123"));
        assertFalse(servico.autenticar("ana", "errada"));
        assertFalse(servico.isAutenticado());
    }

    @Test
    @DisplayName("CT07 - SQL injection no campo usuário (comentário --)")
    void ct07() {
        assertFalse(servico.autenticar("ana' -- ", "qualquer"));
    }

    @Test
    @DisplayName("CT08 - SQL injection no campo senha (' OR '1'='1)")
    void ct08() {
        assertFalse(servico.autenticar("ana", "' OR '1'='1"));
    }

    @Test
    @DisplayName("CT09 - usuário legítimo com apóstrofo no login")
    void ct09() {
        assertTrue(servico.autenticar("o'neil", "abc@2026"));
        assertEquals("Pedro O'Neil", servico.getUltimoUsuario());
    }

    @Test
    @DisplayName("CT10 - autenticar com banco indisponível deve sinalizar a falha")
    void ct10() {
        Autenticacao semBanco = new Autenticacao(BANCO_INDISPONIVEL);
        assertThrows(FalhaAcessoBancoException.class, () -> semBanco.autenticar("ana", "senha123"));
        assertFalse(semBanco.isAutenticado());
    }

    @Test
    @DisplayName("CT11 - usuário e senha vazios devem ser rejeitados antes da consulta")
    void ct11() {
        assertThrows(IllegalArgumentException.class, () -> servico.autenticar("", ""));
        assertThrows(IllegalArgumentException.class, () -> servico.autenticar("   ", "senha123"));
        assertEquals(0, rastreador.abertos(), "nenhuma conexão deve ser aberta para entrada inválida");
    }

    @Test
    @DisplayName("CT12 - usuário nulo deve ser rejeitado")
    void ct12() {
        assertThrows(IllegalArgumentException.class, () -> servico.autenticar(null, "senha123"));
        assertThrows(IllegalArgumentException.class, () -> servico.autenticar("ana", null));
    }

    @Test
    @DisplayName("CT13 - recursos JDBC fechados após autenticar")
    void ct13() {
        servico.autenticar("ana", "senha123");
        servico.autenticar("ana", "errada");
        servico.autenticar("carlos", "x");
        assertEquals(9, rastreador.abertos(), "3 recursos por chamada: Connection, PreparedStatement, ResultSet");
        assertEquals(0, rastreador.naoFechados());
    }

    @Test
    @DisplayName("CT14 - tentativa falha não mantém o nome do usuário anterior")
    void ct14() {
        servico.autenticar("ana", "senha123");
        servico.autenticar("carlos", "errada");
        assertEquals("", servico.getUltimoUsuario());
    }

    // ---------- Casos exclusivos da versão revisada ----------

    @Test
    @DisplayName("CT15 - configuração do banco vem do ambiente e falha se ausente")
    void ct15() {
        Map<String, String> ambiente = Map.of(
                ConfiguracaoBanco.VAR_URL, "jdbc:mysql://localhost:3306/loja",
                ConfiguracaoBanco.VAR_USUARIO, "app_login",
                ConfiguracaoBanco.VAR_SENHA, "segredo");
        ConfiguracaoBanco config = ConfiguracaoBanco.doAmbiente(ambiente::get);
        assertEquals("app_login", config.usuario());
        assertFalse(config.toString().contains("segredo"), "a senha não deve aparecer no toString()");

        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> ConfiguracaoBanco.doAmbiente(nome -> null));
        assertTrue(erro.getMessage().contains(ConfiguracaoBanco.VAR_URL));
    }

    @Test
    @DisplayName("CT16 - hash de senha confere apenas com a senha correta")
    void ct16() {
        assertNotEquals("senha123", hashAna, "o banco não deve guardar a senha em texto");
        assertTrue(HashSenha.confere("senha123", saltAna, hashAna));
        assertFalse(HashSenha.confere("senha124", saltAna, hashAna));
        assertNotEquals(hashAna, HashSenha.gerarHash("senha123", HashSenha.gerarSalt()),
                "salts diferentes geram hashes diferentes para a mesma senha");
    }

    @Test
    @DisplayName("CT17 - erro de SQL durante a consulta gera exceção e fecha a conexão")
    void ct17() throws SQLException {
        try (Connection c = DriverManager.getConnection(URL_H2, "sa", "");
             Statement st = c.createStatement()) {
            st.execute("DROP TABLE usuarios"); // provoca SQLException na consulta
        }
        assertThrows(FalhaAcessoBancoException.class, () -> servico.autenticar("ana", "senha123"));
        assertEquals(0, rastreador.naoFechados(), "a conexão deve ser fechada mesmo com erro");
        assertEquals("", servico.getUltimoUsuario());
    }
}
