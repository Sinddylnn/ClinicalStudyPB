package br.edu.uepb.clinicalstudypb.estudos;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

// <-------------------DADOS DE DEMONSTRAÇÃO DO PARTICIPANTE------------------->
/**
 * Verifica a carga da T4063 em schemas isolados do PostgreSQL de testes.
 *
 * @author Luiz
 * @version 2.0
 * @since 02/12/2026
 */
@EnabledIfEnvironmentVariable(named = "CLINICALSTUDYPB_TEST_DB_URL", matches = ".+")
class DadosDemonstracaoParticipanteIT {

    /**
     * Verifica a participação e as visitas geradas em um banco novo.
     *
     * @throws SQLException se a conexão ou consulta falhar
     * @since 2.0
     */
    @Test
    void migraBancoLimpoAteV13ComDadosDoParticipante() throws SQLException {
        verificarMigracao(false);
    }

    /**
     * Aplica a V13 sobre a V12 com dados existentes e verifica sua preservação
     * e a ausência de duplicação ao executar o Flyway novamente.
     *
     * @throws SQLException se a conexão ou consulta falhar
     * @since 2.0
     */
    @Test
    void evoluiBancoV12PreservandoDadosSemDuplicarDemonstracao() throws SQLException {
        verificarMigracao(true);
    }

    /**
     * Verifica que um e-mail de demonstração alterado não impede a migração.
     *
     * @param conta conta fictícia cujo e-mail será alterado
     * @throws SQLException se a conexão ou consulta falhar
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {"pesquisador", "coordenador", "participante"})
    void ignoraCargaQuandoEmailDaContaFoiAlterado(String conta) throws SQLException {
        verificarCargaIgnorada(conta, "email = '" + conta + ".alterado@clinicalstudypb.test'");
    }

    /**
     * Verifica que a carga não utiliza nem reativa uma conta desativada.
     *
     * @param conta conta fictícia que será desativada
     * @throws SQLException se a conexão ou consulta falhar
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {"pesquisador", "coordenador", "participante"})
    void ignoraCargaQuandoContaEstaDesativada(String conta) throws SQLException {
        verificarCargaIgnorada(conta, "ativo = FALSE");
    }

    /**
     * Verifica a contingência diante de um perfil incompatível persistido.
     * A alteração direta no banco simula um estado excepcional, sem passar pelo service.
     *
     * @param conta conta fictícia que terá o perfil alterado
     * @throws SQLException se a conexão ou consulta falhar
     * @since 2.0
     */
    @ParameterizedTest
    @ValueSource(strings = {"pesquisador", "coordenador", "participante"})
    void ignoraCargaQuandoContaTemPerfilIncompativel(String conta) throws SQLException {
        verificarCargaIgnorada(conta, "perfil = 'ADMINISTRADOR'");
    }

    /**
     * Aplica a V13 sobre uma V12 com conta indisponível e verifica que a carga
     * é ignorada integralmente, preservando os registros existentes.
     *
     * @param conta prefixo do e-mail da conta fictícia
     * @param alteracao atribuição SQL definida pelos cenários de teste
     * @throws SQLException se a conexão ou consulta falhar
     * @since 2.0
     */
    private void verificarCargaIgnorada(String conta, String alteracao) throws SQLException {
        String url = System.getenv("CLINICALSTUDYPB_TEST_DB_URL");
        String usuario = System.getenv("CLINICALSTUDYPB_TEST_DB_USER");
        String senha = System.getenv("CLINICALSTUDYPB_TEST_DB_PASSWORD");
        String schema = "teste_demo_" + UUID.randomUUID().toString().replace("-", "");

        try (var conexao = DriverManager.getConnection(url, usuario, senha);
             var sql = conexao.createStatement()) {
            try {
                Flyway.configure().dataSource(url, usuario, senha).schemas(schema).defaultSchema(schema)
                        .target("12").load().migrate();
                sql.execute("SET search_path TO " + schema);
                assertThat(sql.executeUpdate("""
                        INSERT INTO participacoes (estudo_id, participante_id, data_inclusao)
                        SELECT e.id, u.id, CURRENT_TIMESTAMP
                        FROM estudos e CROSS JOIN usuarios u
                        WHERE e.titulo = 'Estudo de Acompanhamento Cardiovascular'
                          AND u.email = 'participante@clinicalstudypb.test'
                        """)).isEqualTo(1);

                assertThat(sql.executeUpdate("UPDATE usuarios SET " + alteracao
                        + " WHERE email = '" + conta + "@clinicalstudypb.test'")).isEqualTo(1);
                Map<String, List<String>> registrosAnteriores = consultarRegistrosDaCarga(sql);

                Flyway flyway = Flyway.configure().dataSource(url, usuario, senha)
                        .schemas(schema).defaultSchema(schema).target("13").load();
                flyway.migrate();
                assertThat(contar(sql, "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '13' AND success"))
                        .isEqualTo(1);
                assertThat(consultarRegistrosDaCarga(sql)).isEqualTo(registrosAnteriores);
                assertThat(contar(sql, "SELECT COUNT(*) FROM estudos "
                        + "WHERE titulo = 'Estudo de Demonstração do Participante'")).isZero();

                flyway.migrate();
                assertThat(contar(sql, "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '13' AND success"))
                        .isEqualTo(1);
                assertThat(consultarRegistrosDaCarga(sql)).isEqualTo(registrosAnteriores);
            } finally {
                sql.execute("SET search_path TO public");
                sql.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
    }

    /**
     * Recupera os registros completos das tabelas utilizadas pela carga.
     *
     * @param sql comando JDBC do schema de testes
     * @return registros ordenados por identificador, agrupados por tabela
     * @throws SQLException se alguma consulta falhar
     * @since 2.0
     */
    private Map<String, List<String>> consultarRegistrosDaCarga(Statement sql) throws SQLException {
        Map<String, List<String>> registros = new LinkedHashMap<>();
        for (String tabela : List.of("usuarios", "estudos", "protocolos", "criterios", "visitas_previstas",
                "atividades_previstas", "candidatos", "avaliacoes_elegibilidade", "respostas_elegibilidade",
                "consentimentos", "participacoes", "visitas_agendadas")) {
            registros.put(tabela, consultarLinhas(sql, "SELECT row_to_json(r)::text FROM " + tabela
                    + " r ORDER BY id"));
        }
        return registros;
    }

    /**
     * Prepara um schema descartável e verifica os dados após a migração.
     *
     * @param bancoExistente indica se a V12 deve ser aplicada antes da V13
     * @throws SQLException se a conexão ou consulta falhar
     * @since 2.0
     */
    private void verificarMigracao(boolean bancoExistente) throws SQLException {
        String url = System.getenv("CLINICALSTUDYPB_TEST_DB_URL");
        String usuario = System.getenv("CLINICALSTUDYPB_TEST_DB_USER");
        String senha = System.getenv("CLINICALSTUDYPB_TEST_DB_PASSWORD");
        String schema = "teste_demo_" + UUID.randomUUID().toString().replace("-", "");

        try (var conexao = DriverManager.getConnection(url, usuario, senha);
             var sql = conexao.createStatement()) {
            try {
                List<String> estudosAnteriores = List.of();
                List<String> participacoesAnteriores = List.of();
                List<String> usuariosAnteriores = List.of();
                if (bancoExistente) {
                    Flyway.configure().dataSource(url, usuario, senha).schemas(schema).defaultSchema(schema)
                            .target("12").load().migrate();
                    sql.execute("SET search_path TO " + schema);
                    assertThat(sql.executeUpdate("""
                            INSERT INTO participacoes (estudo_id, participante_id, data_inclusao)
                            SELECT e.id, u.id, CURRENT_TIMESTAMP
                            FROM estudos e CROSS JOIN usuarios u
                            WHERE e.titulo = 'Estudo de Acompanhamento Cardiovascular'
                              AND u.email = 'participante@clinicalstudypb.test'
                            """)).isEqualTo(1);
                    estudosAnteriores = consultarLinhas(sql, "SELECT row_to_json(e)::text FROM estudos e ORDER BY id");
                    participacoesAnteriores = consultarLinhas(sql,
                            "SELECT row_to_json(p)::text FROM participacoes p ORDER BY id");
                    usuariosAnteriores = consultarLinhas(sql, "SELECT row_to_json(u)::text FROM usuarios u ORDER BY id");
                }

                LocalDate antes = hojeNoBanco(sql);
                Flyway flyway = Flyway.configure().dataSource(url, usuario, senha)
                        .schemas(schema).defaultSchema(schema).target("13").load();
                flyway.migrate();
                sql.execute("SET search_path TO " + schema);
                LocalDate depois = hojeNoBanco(sql);
                conferirDemonstracao(sql, antes, depois);
                assertThat(contar(sql, "SELECT COUNT(*) FROM usuarios")).isEqualTo(4);
                assertThat(contar(sql, "SELECT COUNT(*) FROM estudos")).isEqualTo(3);
                assertThat(contar(sql, "SELECT COUNT(*) FROM participacoes"))
                        .isEqualTo(bancoExistente ? 2 : 1);

                if (bancoExistente) {
                    assertThat(consultarLinhas(sql, "SELECT row_to_json(e)::text FROM estudos e "
                            + "WHERE titulo <> 'Estudo de Demonstração do Participante' ORDER BY id"))
                            .isEqualTo(estudosAnteriores);
                    assertThat(consultarLinhas(sql, "SELECT row_to_json(p)::text FROM participacoes p "
                            + "WHERE estudo_id NOT IN (SELECT id FROM estudos "
                            + "WHERE titulo = 'Estudo de Demonstração do Participante') ORDER BY id"))
                            .isEqualTo(participacoesAnteriores);
                    assertThat(consultarLinhas(sql, "SELECT row_to_json(u)::text FROM usuarios u ORDER BY id"))
                            .isEqualTo(usuariosAnteriores);
                    flyway.migrate();
                    conferirDemonstracao(sql, antes, depois);
                    assertThat(contar(sql, "SELECT COUNT(*) FROM estudos")).isEqualTo(3);
                    assertThat(contar(sql, "SELECT COUNT(*) FROM participacoes")).isEqualTo(2);
                    assertThat(contar(sql, "SELECT COUNT(*) FROM visitas_agendadas")).isEqualTo(3);
                }
            } finally {
                sql.execute("SET search_path TO public");
                sql.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
    }

    /**
     * Confere a versão aplicada, os vínculos do recrutamento e as visitas.
     *
     * @param sql comando JDBC do schema de testes
     * @param antes dia local antes da migração
     * @param depois dia local após a migração
     * @throws SQLException se alguma consulta falhar
     * @since 2.0
     */
    private void conferirDemonstracao(Statement sql, LocalDate antes, LocalDate depois) throws SQLException {
        assertThat(contar(sql, "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '13' AND success"))
                .isEqualTo(1);

        long participacaoId;
        long protocoloId;
        LocalDate diaMigracao;
        try (var dados = sql.executeQuery("""
                SELECT p.id AS participacao_id, pr.id AS protocolo_id, e.data_inicio, e.data_fim,
                       (p.data_inclusao AT TIME ZONE 'America/Recife')::date AS inclusao
                FROM participacoes p
                JOIN usuarios u ON u.id = p.participante_id
                JOIN estudos e ON e.id = p.estudo_id
                JOIN usuarios pesquisador ON pesquisador.id = e.responsavel_id
                JOIN usuarios coordenador ON coordenador.id = e.coordenador_id
                JOIN protocolos pr ON pr.estudo_id = e.id
                JOIN candidatos c ON c.id = p.candidato_id AND c.estudo_id = e.id
                JOIN avaliacoes_elegibilidade a ON a.candidato_id = c.id
                JOIN respostas_elegibilidade r ON r.avaliacao_id = a.id
                JOIN criterios cr ON cr.id = r.criterio_id AND cr.protocolo_id = pr.id
                JOIN consentimentos co ON co.candidato_id = c.id
                WHERE u.email = 'participante@clinicalstudypb.test' AND u.perfil = 'PARTICIPANTE' AND u.ativo
                  AND e.titulo = 'Estudo de Demonstração do Participante' AND e.estado = 'EXECUCAO'
                  AND pesquisador.email = 'pesquisador@clinicalstudypb.test'
                  AND pesquisador.perfil = 'PESQUISADOR' AND pesquisador.ativo
                  AND coordenador.email = 'coordenador@clinicalstudypb.test'
                  AND coordenador.perfil = 'COORDENADOR' AND coordenador.ativo
                  AND p.situacao = 'ATIVA' AND p.data_retirada IS NULL
                  AND c.email = u.email AND c.elegibilidade = 'ELEGIVEL' AND c.consentimento = 'ACEITOU'
                  AND pr.sem_criterios_exclusao AND cr.tipo = 'INCLUSAO' AND r.resposta = 'ATENDIDO'
                  AND a.avaliado_por_id = coordenador.id AND co.registrado_por_id = coordenador.id
                  AND co.resposta = 'ACEITOU'
                  AND (a.avaliado_em AT TIME ZONE 'America/Recife') < co.registrado_em
                  AND co.registrado_em < p.data_inclusao
                """)) {
            assertThat(dados.next()).isTrue();
            participacaoId = dados.getLong("participacao_id");
            protocoloId = dados.getLong("protocolo_id");
            diaMigracao = dados.getObject("data_inicio", LocalDate.class).plusDays(30);
            assertThat(diaMigracao).isBetween(antes, depois);
            assertThat(dados.getObject("data_fim", LocalDate.class)).isEqualTo(diaMigracao.plusDays(120));
            assertThat(dados.getObject("inclusao", LocalDate.class)).isEqualTo(diaMigracao.minusDays(14));
            assertThat(dados.next()).isFalse();
        }

        assertThat(contar(sql, "SELECT COUNT(*) FROM criterios WHERE protocolo_id = " + protocoloId)).isEqualTo(1);
        assertThat(contar(sql, "SELECT COUNT(*) FROM visitas_previstas WHERE protocolo_id = " + protocoloId)).isEqualTo(3);
        assertThat(contar(sql, "SELECT COUNT(*) FROM atividades_previstas a JOIN visitas_previstas v "
                + "ON v.id = a.visita_prevista_id WHERE v.protocolo_id = " + protocoloId)).isEqualTo(3);

        try (var visitas = sql.executeQuery("""
                SELECT vp.nome, vp.ordem, vp.protocolo_id, v.situacao,
                       (v.data_hora AT TIME ZONE 'America/Recife')::date AS dia,
                       v.presenca_confirmada_em, v.registrado_por_id, v.registrado_em,
                       v.registrado_em >= v.data_hora AS registro_valido,
                       u.email AS registrador
                FROM visitas_agendadas v JOIN visitas_previstas vp ON vp.id = v.visita_prevista_id
                LEFT JOIN usuarios u ON u.id = v.registrado_por_id
                WHERE v.participacao_id = %d
                ORDER BY vp.ordem
                """.formatted(participacaoId))) {
            String[] nomes = {"Visita inicial", "Acompanhamento", "Avaliação final"};
            int[] dias = {-7, 30, 60};
            for (int i = 0; i < nomes.length; i++) {
                assertThat(visitas.next()).isTrue();
                assertThat(visitas.getString("nome")).isEqualTo(nomes[i]);
                assertThat(visitas.getInt("ordem")).isEqualTo(i + 1);
                assertThat(visitas.getLong("protocolo_id")).isEqualTo(protocoloId);
                assertThat(visitas.getObject("dia", LocalDate.class)).isEqualTo(diaMigracao.plusDays(dias[i]));
                assertThat(visitas.getObject("presenca_confirmada_em")).isNull();
                if (i == 0) {
                    assertThat(visitas.getString("situacao")).isEqualTo("REALIZADA");
                    assertThat(visitas.getString("registrador")).isEqualTo("coordenador@clinicalstudypb.test");
                    assertThat(visitas.getBoolean("registro_valido")).isTrue();
                } else {
                    assertThat(visitas.getString("situacao")).isEqualTo("AGENDADA");
                    assertThat(visitas.getObject("registrado_por_id")).isNull();
                    assertThat(visitas.getObject("registrado_em")).isNull();
                }
            }
            assertThat(visitas.next()).isFalse();
        }
        assertThat(contar(sql, "SELECT COUNT(*) FROM solicitacoes_reagendamento s JOIN visitas_agendadas v "
                + "ON v.id = s.visita_agendada_id WHERE v.participacao_id = " + participacaoId)).isZero();
        assertThat(contar(sql, "SELECT COUNT(*) FROM solicitacoes_retirada WHERE participacao_id = "
                + participacaoId)).isZero();
    }

    /**
     * Lê o dia de calendário usado pela migração.
     *
     * @param sql comando JDBC
     * @return data no fuso do acompanhamento
     * @throws SQLException se a consulta falhar
     * @since 2.0
     */
    private LocalDate hojeNoBanco(Statement sql) throws SQLException {
        try (var dados = sql.executeQuery("SELECT (CURRENT_TIMESTAMP AT TIME ZONE 'America/Recife')::date")) {
            assertThat(dados.next()).isTrue();
            return dados.getObject(1, LocalDate.class);
        }
    }

    /**
     * Executa uma consulta de contagem.
     *
     * @param sql comando JDBC
     * @param consulta consulta SQL de contagem
     * @return quantidade encontrada
     * @throws SQLException se a consulta falhar
     * @since 2.0
     */
    private long contar(Statement sql, String consulta) throws SQLException {
        try (var dados = sql.executeQuery(consulta)) {
            assertThat(dados.next()).isTrue();
            return dados.getLong(1);
        }
    }

    /**
     * Recupera os registros em ordem para verificar sua preservação.
     *
     * @param sql comando JDBC
     * @param consulta consulta que retorna uma coluna textual
     * @return registros consultados
     * @throws SQLException se a consulta falhar
     * @since 2.0
     */
    private List<String> consultarLinhas(Statement sql, String consulta) throws SQLException {
        List<String> linhas = new ArrayList<>();
        try (var dados = sql.executeQuery(consulta)) {
            while (dados.next()) {
                linhas.add(dados.getString(1));
            }
        }
        return linhas;
    }
}
