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
 * @version 2.0
 * @since 05/12/2026
 */
class SenhaAlteracaoEntradaTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    /**
     * Cria o validador usado nos cenários da classe.
     *
     * @since 2.0
     */
    @BeforeAll
    static void preparar() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    /**
     * Libera os recursos de validação após os cenários.
     *
     * @since 2.0
     */
    @AfterAll
    static void encerrar() {
        fabrica.close();
    }

    /**
     * Rejeita senha atual nula, vazia ou composta apenas por espaços.
     *
     * @param senhaAtual valor recebido para a senha atual
     * @since 2.0
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void senhaAtualObrigatoria(String senhaAtual) {
        assertThat(validador.validate(new SenhaAlteracaoEntrada(senhaAtual, "novaSenha123")))
                .anyMatch(erro -> erro.getPropertyPath().toString().equals("senhaAtual"));
    }

    /**
     * Rejeita senha nova vazia ou com menos de oito caracteres.
     *
     * @param novaSenha valor recebido para a nova senha
     * @since 2.0
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"        ", "1234567"})
    void novaSenhaObrigatoriaEComTamanhoMinimo(String novaSenha) {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", novaSenha)))
                .anyMatch(erro -> erro.getPropertyPath().toString().equals("novaSenha"));
    }

    /**
     * Aceita uma nova senha com exatamente oito caracteres.
     *
     * @since 2.0
     */
    @Test
    void aceitaOitoCaracteres() {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", "12345678")))
                .isEmpty();
    }

    /**
     * Aceita nova senha ASCII com exatamente 72 bytes.
     *
     * @since 2.0
     */
    @Test
    void aceitaExatamente72BytesAscii() {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", "a".repeat(72))))
                .isEmpty();
    }

    /**
     * Aceita 36 caracteres acentuados que totalizam 72 bytes UTF-8.
     *
     * @since 2.0
     */
    @Test
    void aceitaExatamente72BytesComAcentos() {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", "á".repeat(36))))
                .isEmpty();
    }

    /**
     * Rejeita nova senha ASCII que ultrapassa o limite de 72 bytes.
     *
     * @since 2.0
     */
    @Test
    void rejeita73BytesAsciiNoCampoNovaSenha() {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", "a".repeat(73))))
                .anyMatch(erro -> erro.getPropertyPath().toString().equals("novaSenha"));
    }

    /**
     * Rejeita nova senha acentuada que totaliza 73 bytes UTF-8.
     *
     * @since 2.0
     */
    @Test
    void rejeita73BytesComAcentosNoCampoNovaSenha() {
        assertThat(validador.validate(new SenhaAlteracaoEntrada("senhaAtual123", "á".repeat(36) + "a")))
                .anyMatch(erro -> erro.getPropertyPath().toString().equals("novaSenha"));
    }

    /**
     * Preserva espaços externos das senhas, sem normalizá-las.
     *
     * @since 2.0
     */
    @Test
    void preservaOsEspacosDasSenhas() {
        SenhaAlteracaoEntrada entrada = new SenhaAlteracaoEntrada(" atual123 ", " nova123 ");

        assertThat(validador.validate(entrada)).isEmpty();
        assertThat(entrada.senhaAtual()).isEqualTo(" atual123 ");
        assertThat(entrada.novaSenha()).isEqualTo(" nova123 ");
    }

    /**
     * Oculta os valores das senhas na representação textual da entrada.
     *
     * @since 2.0
     */
    @Test
    void naoExpoeSenhasNaRepresentacaoTextual() {
        SenhaAlteracaoEntrada entrada = new SenhaAlteracaoEntrada("segredoAtual", "segredoNovo");

        assertThat(entrada.toString()).doesNotContain("segredoAtual", "segredoNovo");
    }
}
