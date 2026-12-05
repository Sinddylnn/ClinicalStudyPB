package br.edu.uepb.clinicalstudypb.usuarios.api;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Verifica os campos obrigatórios e os limites da entrada de troca de senha.
 *
 * @author Luiz
 * @version 1.0
 * @since 05/12/2026
 */
class SenhaAlteracaoEntradaTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void preparar() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void encerrar() {
        fabrica.close();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void senhaAtualObrigatoria(String senhaAtual) {
        assertThat(validador.validate(new SenhaAlteracaoEntrada(senhaAtual, "novaSenha123")))
                .anyMatch(erro -> erro.getPropertyPath().toString().equals("senhaAtual"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"        ", "1234567"})
    void novaSenhaObrigatoriaEComTamanhoMinimo(String novaSenha) {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", novaSenha)))
                .anyMatch(erro -> erro.getPropertyPath().toString().equals("novaSenha"));
    }

    @Test
    void aceitaOitoCaracteres() {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", "12345678")))
                .isEmpty();
    }

    @Test
    void aceitaExatamente72BytesAscii() {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", "a".repeat(72))))
                .isEmpty();
    }

    @Test
    void aceitaExatamente72BytesComAcentos() {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", "á".repeat(36))))
                .isEmpty();
    }

    @Test
    void rejeita73BytesAsciiNoCampoNovaSenha() {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", "a".repeat(73))))
                .anyMatch(erro -> erro.getPropertyPath().toString().equals("novaSenha"));
    }

    @Test
    void rejeita73BytesComAcentosNoCampoNovaSenha() {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", "á".repeat(36) + "a")))
                .anyMatch(erro -> erro.getPropertyPath().toString().equals("novaSenha"));
    }

    @Test
    void preservaOsEspacosDasSenhas() {
        SenhaAlteracaoEntrada entrada = new SenhaAlteracaoEntrada(" atual123 ", " nova123 ");

        assertThat(validador.validate(entrada)).isEmpty();
        assertThat(entrada.senhaAtual()).isEqualTo(" atual123 ");
        assertThat(entrada.novaSenha()).isEqualTo(" nova123 ");
    }

    @Test
    void naoExpoeSenhasNaRepresentacaoTextual() {
        SenhaAlteracaoEntrada entrada = new SenhaAlteracaoEntrada("segredoAtual", "segredoNovo");

        assertThat(entrada.toString()).doesNotContain("segredoAtual", "segredoNovo");
    }
}
