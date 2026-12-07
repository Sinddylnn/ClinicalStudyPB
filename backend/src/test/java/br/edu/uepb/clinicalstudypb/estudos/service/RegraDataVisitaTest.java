package br.edu.uepb.clinicalstudypb.estudos.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.usuarios.PerfilUsuario;
import br.edu.uepb.clinicalstudypb.usuarios.Usuario;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// <-------------------REGRA DE DATA DAS VISITAS------------------->
/**
 * Testa a validação compartilhada das datas de visitas.
 *
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
class RegraDataVisitaTest {

    private static final ZoneId ZONA = ZoneId.of("America/Recife");

    private Estudo estudo;

    /**
     * Prepara os dados, usuários e vínculos necessários ao cenário de teste.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        LocalDate hoje = LocalDate.now(ZONA);
        Usuario pesquisador = new Usuario(
                "Pesquisador", "pesq@teste.com", "senha", PerfilUsuario.PESQUISADOR);
        estudo = new Estudo(
                "Estudo", "Objetivo", pesquisador,
                hoje.plusDays(1), hoje.plusDays(90), 20);
    }

    /**
     * Rejeita a validação quando a data da visita é nula.
     *
     * @since 2.0
     */
    @Test
    void dataNulaRejeita() {
        assertInvalida(null);
    }

    /**
     * Rejeita uma data anterior ao dia atual em Recife.
     *
     * @since 2.0
     */
    @Test
    void ontemRejeita() {
        assertInvalida(LocalDate.now(ZONA).minusDays(1).atStartOfDay(ZONA).toInstant());
    }

    /**
     * Hoje aceita quando dentro do período.
     *
     * @since 2.0
     */
    @Test
    void hojeAceitaQuandoDentroDoPeriodo() {
        estudo = new Estudo(
                "Estudo", "Objetivo", estudo.getResponsavel(),
                LocalDate.now(ZONA).minusDays(10), LocalDate.now(ZONA).plusDays(90), 20);
        assertThatCode(() -> RegraDataVisita.validar(estudo,
                LocalDate.now(ZONA).atTime(LocalTime.NOON).atZone(ZONA).toInstant()))
                .doesNotThrowAnyException();
    }

    /**
     * Rejeita uma data anterior ao início do período do estudo.
     *
     * @since 2.0
     */
    @Test
    void diaAntesDoInicioRejeita() {
        assertInvalida(estudo.getDataInicio().minusDays(1).atStartOfDay(ZONA).toInstant());
    }

    /**
     * Rejeita uma data posterior ao fim do período do estudo.
     *
     * @since 2.0
     */
    @Test
    void diaDepoisDoFimRejeita() {
        assertInvalida(estudo.getDataFim().plusDays(1).atStartOfDay(ZONA).toInstant());
    }

    /**
     * Aceita a solicitação às 22 horas do último dia do estudo em Recife.
     *
     * @since 2.0
     */
    @Test
    void ultimoDiaAs22HorasEmRecifeAceita() {
        Estudo terminaHoje = new Estudo(
                "Estudo", "Objetivo", estudo.getResponsavel(),
                LocalDate.now(ZONA).minusDays(10), LocalDate.now(ZONA), 20);
        Instant instant = LocalDate.now(ZONA).atTime(22, 0).atZone(ZONA).toInstant();

        assertThatCode(() -> RegraDataVisita.validar(terminaHoje, instant))
                .doesNotThrowAnyException();
    }

    /**
     * Aceita uma visita no primeiro dia do período do estudo.
     *
     * @since 2.0
     */
    @Test
    void primeiroDiaDoEstudoAceita() {
        assertThatCode(() -> RegraDataVisita.validar(estudo,
                estudo.getDataInicio().atStartOfDay(ZONA).toInstant()))
                .doesNotThrowAnyException();
    }

    /**
     * Verifica que a data informada é rejeitada pela regra de validação da visita.
     *
     * @param dataHora data e hora submetidas à validação
     * @since 2.0
     */
    private void assertInvalida(Instant dataHora) {
        assertThatThrownBy(() -> RegraDataVisita.validar(estudo, dataHora))
                .isInstanceOfSatisfying(RegraNegocioException.class,
                        erro -> assertThat(erro.getCodigo())
                                .isEqualTo("DATA_VISITA_INVALIDA"));
    }
}
