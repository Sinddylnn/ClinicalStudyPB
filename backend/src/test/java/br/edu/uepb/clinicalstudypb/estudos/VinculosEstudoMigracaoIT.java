package br.edu.uepb.clinicalstudypb.estudos;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// <-------------------VÍNCULOS ENTRE CONTAS E ESTUDOS (RF31)------------------->
/**
 * Verifica a V15 em schemas isolados do PostgreSQL de testes: a cópia dos
 * vínculos existentes, a preservação das contas e dos dados de origem, as
 * restrições da nova tabela e a sincronização feita pelos gatilhos.
 *
 * @version 1.0
 * @since 16/12/2026
 */
@EnabledIfEnvironmentVariable(named = "CLINICALSTUDYPB_TEST_DB_URL", matches = ".+")
class VinculosEstudoMigracaoIT {

    private static final String VINCULOS_ESPERADOS = """
            SELECT estudo_id || '|' || usuario_id || '|' || papel FROM (
                SELECT id AS estudo_id, responsavel_id AS usuario_id, 'PESQUISADOR' AS papel FROM estudos
                UNION ALL
                SELECT id, coordenador_id, 'COORDENADOR' FROM estudos WHERE coordenador_id IS NOT NULL
                UNION ALL
                SELECT estudo_id, participante_id, 'PARTICIPANTE' FROM participacoes
            ) v ORDER BY 1
            """;

    private static final String VINCULOS_GRAVADOS =
            "SELECT estudo_id || '|' || usuario_id || '|' || papel FROM vinculos_estudo ORDER BY 1";

    /**
     * Aplica a V15 sobre uma V14 com dados e confere que cada vínculo antigo
     * virou exatamente um vínculo novo, sem alterar contas nem dados de origem.
     *
     * @throws SQLException se a conexão ou consulta falhar
     * @since 1.0
     */
    @Test
    void migraVinculosExistentesPreservandoContasEDados() throws SQLException {
        emSchemaIsolado((flyway, sql) -> {
            migrarAte(flyway, "14");
            prepararDadosAlemDaDemonstracao(sql);
            List<String> esperados = consultarLinhas(sql, VINCULOS_ESPERADOS);
            Map<String, List<String>> origemAntes = consultarOrigem(sql);

            migrarAte(flyway, "15");

            assertThat(contar(sql, "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '15' AND success"))
                    .isEqualTo(1);
            assertThat(consultarOrigem(sql)).isEqualTo(origemAntes);
            assertThat(consultarLinhas(sql, VINCULOS_GRAVADOS)).isEqualTo(esperados);
            assertThat(consultarLinhas(sql, "SELECT DISTINCT papel FROM vinculos_estudo ORDER BY 1"))
                    .containsExactly("COORDENADOR", "PARTICIPANTE", "PESQUISADOR");
            // A participação retirada continua vinculada ao estudo
            assertThat(contar(sql, """
                    SELECT COUNT(*) FROM vinculos_estudo v
                    JOIN participacoes p ON p.estudo_id = v.estudo_id AND p.participante_id = v.usuario_id
                    WHERE v.papel = 'PARTICIPANTE' AND p.situacao = 'RETIRADA'
                    """)).isEqualTo(1);

            // Executar o Flyway de novo não duplica vínculos
            flyway.migrate();
            assertThat(consultarLinhas(sql, VINCULOS_GRAVADOS)).isEqualTo(esperados);
        });
    }

    /**
     * Confere que um banco novo, só com a demonstração, também recebe os vínculos.
     *
     * @throws SQLException se a conexão ou consulta falhar
     * @since 1.0
     */
    @Test
    void migraBancoLimpoComVinculosDaDemonstracao() throws SQLException {
        emSchemaIsolado((flyway, sql) -> {
            migrarAte(flyway, "15");
            assertThat(consultarLinhas(sql, VINCULOS_GRAVADOS)).isEqualTo(consultarLinhas(sql, VINCULOS_ESPERADOS));
            assertThat(contar(sql, """
                    SELECT COUNT(*) FROM vinculos_estudo v JOIN usuarios u ON u.id = v.usuario_id
                    JOIN estudos e ON e.id = v.estudo_id
                    WHERE u.email = 'participante@clinicalstudypb.test' AND v.papel = 'PARTICIPANTE'
                      AND e.titulo = 'Estudo de Demonstração do Participante'
                    """)).isEqualTo(1);
        });
    }

    /**
     * Confere a regra do RF31: a mesma conta pode ter papéis diferentes em
     * estudos diferentes, mas um único papel por estudo, e cada estudo tem um
     * único pesquisador.
     *
     * @throws SQLException se a conexão ou consulta falhar
     * @since 1.0
     */
    @Test
    void aceitaPapeisEmEstudosDiferentesERecusaDoisPapeisNoMesmoEstudo() throws SQLException {
        emSchemaIsolado((flyway, sql) -> {
            migrarAte(flyway, "15");
            long pesquisador = idDaConta(sql, "pesquisador");
            long coordenador = idDaConta(sql, "coordenador");
            long estudoProprio = idDoEstudo(sql, "Estudo de Acompanhamento Cardiovascular");
            long outroEstudo = criarEstudo(sql, coordenador, null);

            assertThat(sql.executeUpdate("INSERT INTO vinculos_estudo (usuario_id, estudo_id, papel) VALUES ("
                    + pesquisador + ", " + outroEstudo + ", 'PARTICIPANTE')")).isEqualTo(1);
            assertThat(consultarLinhas(sql, "SELECT papel FROM vinculos_estudo WHERE usuario_id = "
                    + pesquisador + " AND estudo_id IN (" + estudoProprio + ", " + outroEstudo
                    + ") ORDER BY estudo_id = " + outroEstudo))
                    .containsExactly("PESQUISADOR", "PARTICIPANTE");

            assertThatThrownBy(() -> sql.executeUpdate("INSERT INTO vinculos_estudo (usuario_id, estudo_id, papel) "
                    + "VALUES (" + pesquisador + ", " + estudoProprio + ", 'PARTICIPANTE')"))
                    .isInstanceOf(SQLException.class)
                    .hasMessageContaining("uk_vinculos_estudo_conta");
            long outroPesquisador = criarConta(sql, "outro.pesquisador", "PESQUISADOR");
            assertThatThrownBy(() -> sql.executeUpdate("INSERT INTO vinculos_estudo (usuario_id, estudo_id, papel) "
                    + "VALUES (" + outroPesquisador + ", " + estudoProprio + ", 'PESQUISADOR')"))
                    .isInstanceOf(SQLException.class)
                    .hasMessageContaining("uk_vinculos_estudo_pesquisador");
        });
    }

    /**
     * Confere que os gatilhos repetem em {@code vinculos_estudo} as mudanças
     * feitas nas colunas antigas, que o código ainda usa.
     *
     * @throws SQLException se a conexão ou consulta falhar
     * @since 1.0
     */
    @Test
    void gatilhosMantemVinculosSincronizadosComAsColunasAntigas() throws SQLException {
        emSchemaIsolado((flyway, sql) -> {
            migrarAte(flyway, "15");
            long pesquisador = idDaConta(sql, "pesquisador");
            long coordenador = idDaConta(sql, "coordenador");
            long participante = idDaConta(sql, "participante");
            long outroCoordenador = criarConta(sql, "outro.coordenador", "COORDENADOR");

            long estudo = criarEstudo(sql, pesquisador, coordenador);
            assertThat(vinculosDoEstudo(sql, estudo))
                    .containsExactly(pesquisador + "|PESQUISADOR", coordenador + "|COORDENADOR");

            sql.executeUpdate("UPDATE estudos SET coordenador_id = " + outroCoordenador + " WHERE id = " + estudo);
            assertThat(vinculosDoEstudo(sql, estudo))
                    .containsExactly(pesquisador + "|PESQUISADOR", outroCoordenador + "|COORDENADOR");

            sql.executeUpdate("UPDATE estudos SET coordenador_id = NULL WHERE id = " + estudo);
            assertThat(vinculosDoEstudo(sql, estudo)).containsExactly(pesquisador + "|PESQUISADOR");

            // Mudanças em outras colunas não mexem nos vínculos
            sql.executeUpdate("UPDATE estudos SET titulo = 'Título alterado' WHERE id = " + estudo);
            assertThat(vinculosDoEstudo(sql, estudo)).containsExactly(pesquisador + "|PESQUISADOR");

            sql.executeUpdate("INSERT INTO participacoes (estudo_id, participante_id, data_inclusao) VALUES ("
                    + estudo + ", " + participante + ", CURRENT_TIMESTAMP)");
            assertThat(vinculosDoEstudo(sql, estudo))
                    .containsExactly(pesquisador + "|PESQUISADOR", participante + "|PARTICIPANTE");

            sql.executeUpdate("UPDATE participacoes SET situacao = 'RETIRADA', data_retirada = CURRENT_TIMESTAMP, "
                    + "motivo_retirada = 'Mudança de cidade', retirada_por_id = " + pesquisador
                    + " WHERE estudo_id = " + estudo);
            assertThat(vinculosDoEstudo(sql, estudo))
                    .containsExactly(pesquisador + "|PESQUISADOR", participante + "|PARTICIPANTE");

            sql.executeUpdate("DELETE FROM participacoes WHERE estudo_id = " + estudo);
            assertThat(vinculosDoEstudo(sql, estudo)).containsExactly(pesquisador + "|PESQUISADOR");

            sql.executeUpdate("DELETE FROM estudos WHERE id = " + estudo);
            assertThat(vinculosDoEstudo(sql, estudo)).isEmpty();
            assertThat(consultarLinhas(sql, VINCULOS_GRAVADOS)).isEqualTo(consultarLinhas(sql, VINCULOS_ESPERADOS));
        });
    }

    /**
     * Confere que a V15 para, sem aplicar nada, quando o banco tem uma conta
     * com dois papéis no mesmo estudo, em vez de descartar um dos vínculos.
     *
     * @throws SQLException se a conexão ou consulta falhar
     * @since 1.0
     */
    @Test
    void interrompeMigracaoQuandoContaTemDoisPapeisNoMesmoEstudo() throws SQLException {
        emSchemaIsolado((flyway, sql) -> {
            migrarAte(flyway, "14");
            long estudo = idDoEstudo(sql, "Estudo de Acompanhamento Cardiovascular");
            // Estado excepcional gravado direto no banco, sem passar pelo service
            sql.executeUpdate("UPDATE estudos SET coordenador_id = responsavel_id WHERE id = " + estudo);

            assertThatThrownBy(() -> migrarAte(flyway, "15"))
                    .isInstanceOf(FlywayException.class)
                    .hasMessageContaining("contas com mais de um papel no mesmo estudo")
                    .hasMessageContaining("estudo " + estudo);
            assertThat(contar(sql, "SELECT COUNT(*) FROM information_schema.tables "
                    + "WHERE table_schema = current_schema() AND table_name = 'vinculos_estudo'")).isZero();
        });
    }

    // <-------------------Preparação dos cenários------------------->

    /**
     * Acrescenta à demonstração um estudo sem coordenador e uma participação retirada.
     *
     * @param sql comando JDBC do schema de testes
     * @throws SQLException se alguma gravação falhar
     */
    private void prepararDadosAlemDaDemonstracao(Statement sql) throws SQLException {
        long outroPesquisador = criarConta(sql, "outro.pesquisador", "PESQUISADOR");
        criarEstudo(sql, outroPesquisador, null);
        assertThat(sql.executeUpdate("""
                INSERT INTO participacoes (estudo_id, participante_id, data_inclusao, situacao,
                                           data_retirada, motivo_retirada, retirada_por_id)
                SELECT e.id, u.id, CURRENT_TIMESTAMP, 'RETIRADA', CURRENT_TIMESTAMP, 'Mudança de cidade',
                       e.coordenador_id
                FROM estudos e CROSS JOIN usuarios u
                WHERE e.titulo = 'Estudo de Acompanhamento Cardiovascular'
                  AND u.email = 'participante@clinicalstudypb.test'
                """)).isEqualTo(1);
    }

    private long criarConta(Statement sql, String nome, String perfil) throws SQLException {
        return contar(sql, "INSERT INTO usuarios (nome, email, senha_hash, perfil) VALUES ('" + nome + "', '"
                + nome + "@clinicalstudypb.test', 'hash', '" + perfil + "') RETURNING id");
    }

    private long criarEstudo(Statement sql, long responsavel, Long coordenador) throws SQLException {
        return contar(sql, "INSERT INTO estudos (titulo, objetivo, responsavel_id, coordenador_id, data_inicio, "
                + "data_fim, limite_participantes) VALUES ('Estudo " + UUID.randomUUID() + "', 'Objetivo', "
                + responsavel + ", " + coordenador + ", DATE '2027-01-01', DATE '2027-06-30', 10) RETURNING id");
    }

    private long idDaConta(Statement sql, String conta) throws SQLException {
        return contar(sql, "SELECT id FROM usuarios WHERE email = '" + conta + "@clinicalstudypb.test'");
    }

    private long idDoEstudo(Statement sql, String titulo) throws SQLException {
        return contar(sql, "SELECT id FROM estudos WHERE titulo = '" + titulo + "'");
    }

    // <-------------------Consultas------------------->

    private List<String> vinculosDoEstudo(Statement sql, long estudo) throws SQLException {
        return consultarLinhas(sql, "SELECT usuario_id || '|' || papel FROM vinculos_estudo WHERE estudo_id = "
                + estudo + " ORDER BY papel <> 'PESQUISADOR', papel");
    }

    /**
     * Recupera as tabelas de onde saem os vínculos, para provar que a V15 não as altera.
     */
    private Map<String, List<String>> consultarOrigem(Statement sql) throws SQLException {
        Map<String, List<String>> registros = new LinkedHashMap<>();
        for (String tabela : List.of("usuarios", "estudos", "participacoes")) {
            registros.put(tabela, consultarLinhas(sql, "SELECT row_to_json(r)::text FROM " + tabela
                    + " r ORDER BY id"));
        }
        return registros;
    }

    private long contar(Statement sql, String consulta) throws SQLException {
        try (var dados = sql.executeQuery(consulta)) {
            assertThat(dados.next()).isTrue();
            return dados.getLong(1);
        }
    }

    private List<String> consultarLinhas(Statement sql, String consulta) throws SQLException {
        List<String> linhas = new ArrayList<>();
        try (var dados = sql.executeQuery(consulta)) {
            while (dados.next()) {
                linhas.add(dados.getString(1));
            }
        }
        return linhas;
    }

    // <-------------------Schema descartável------------------->

    private void migrarAte(Flyway base, String versao) {
        Flyway.configure().configuration(base.getConfiguration()).target(versao).load().migrate();
    }

    /**
     * Cria um schema descartável, executa o cenário nele e o apaga no final.
     *
     * @param cenario passos do teste, com o Flyway do schema e um comando JDBC já posicionado nele
     * @throws SQLException se a conexão falhar
     */
    private void emSchemaIsolado(Cenario cenario) throws SQLException {
        String url = System.getenv("CLINICALSTUDYPB_TEST_DB_URL");
        String usuario = System.getenv("CLINICALSTUDYPB_TEST_DB_USER");
        String senha = System.getenv("CLINICALSTUDYPB_TEST_DB_PASSWORD");
        String schema = "teste_vinculos_" + UUID.randomUUID().toString().replace("-", "");
        Flyway flyway = Flyway.configure().dataSource(url, usuario, senha)
                .schemas(schema).defaultSchema(schema).load();

        try (var conexao = DriverManager.getConnection(url, usuario, senha);
             var sql = conexao.createStatement()) {
            try {
                migrarAte(flyway, "1");
                sql.execute("SET search_path TO " + schema);
                cenario.executar(flyway, sql);
            } finally {
                sql.execute("SET search_path TO public");
                sql.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
    }

    @FunctionalInterface
    private interface Cenario {
        void executar(Flyway flyway, Statement sql) throws SQLException;
    }
}
