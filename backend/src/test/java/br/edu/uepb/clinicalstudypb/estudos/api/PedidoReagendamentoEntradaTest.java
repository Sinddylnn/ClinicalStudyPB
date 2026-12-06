package br.edu.uepb.clinicalstudypb.estudos.api;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// <-------------------VALIDAÇÃO DO PEDIDO DE REAGENDAMENTO------------------->
/**
 * Testa a validação dos dados informados pelo participante.
 *
 * @author Georis
 * @version 2.0
 * @since 28/11/2026
 */
class PedidoReagendamentoEntradaTest {

    private Validator validador;

    /**
     * Verifica o cenário de preparar e o resultado esperado.
     *
     * @since 2.0
     */
    @BeforeEach
    void preparar() {
        validador = Validation.buildDefaultValidatorFactory().getValidator();
    }

    /**
     * Verifica o cenário de data Ausente Reprova e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void dataAusenteReprova() {
        Set<ConstraintViolation<PedidoReagendamentoEntrada>> erros =
                validador.validate(new PedidoReagendamentoEntrada(null, null));

        assertThat(erros).anyMatch(erro ->
                erro.getPropertyPath().toString().equals("dataHoraDesejada"));
    }

    /**
     * Verifica o cenário de motivo Com500 Caracteres Passa e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void motivoCom500CaracteresPassa() {
        PedidoReagendamentoEntrada entrada =
                new PedidoReagendamentoEntrada(Instant.now(), "x".repeat(500));

        assertThat(validador.validate(entrada)).isEmpty();
        assertThat(entrada.motivo()).hasSize(500);
    }

    /**
     * Verifica o cenário de motivo Com501 Caracteres Reprova e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void motivoCom501CaracteresReprova() {
        Set<ConstraintViolation<PedidoReagendamentoEntrada>> erros =
                validador.validate(new PedidoReagendamentoEntrada(
                        Instant.now(), "x".repeat(501)));

        assertThat(erros).anyMatch(erro ->
                erro.getPropertyPath().toString().equals("motivo"));
    }

    /**
     * Verifica o cenário de motivo Com Espacos Nas Pontas E Apardo e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void motivoComEspacosNasPontasEApardo() {
        PedidoReagendamentoEntrada entrada =
                new PedidoReagendamentoEntrada(Instant.now(), "  Consulta médica  ");

        assertThat(entrada.motivo()).isEqualTo("Consulta médica");
    }

    /**
     * Verifica o cenário de motivo So Com Espacos Vira Nulo E Vazio e o resultado esperado.
     *
     * @since 2.0
     */
    @Test
    void motivoSoComEspacosViraNuloEVazio() {
        PedidoReagendamentoEntrada entrada =
                new PedidoReagendamentoEntrada(Instant.now(), "   ");

        assertThat(entrada.motivo()).isEmpty();
        assertThat(validador.validate(entrada)).isEmpty();
    }
}
