package br.edu.uepb.clinicalstudypb.usuarios.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

// <-------------------DADOS RECEBIDOS NA TROCA DE SENHA------------------->
/**
 * Recebe a senha atual e a nova senha sem modificar os valores digitados.
 *
 * @param senhaAtual senha original da conta
 * @param novaSenha nova senha escolhida pelo usuário
 * @author Luiz
 * @version 2.0
 * @since 05/12/2026
 */
@Schema(description = "Credenciais para alterar a própria senha.")
public record SenhaAlteracaoEntrada(
        @Schema(description = "Senha atual da conta.", format = "password",
                accessMode = Schema.AccessMode.WRITE_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Informe a senha atual.")
        String senhaAtual,

        @Schema(description = "Nova senha com pelo menos 8 caracteres e até 72 bytes em UTF-8.",
                format = "password", accessMode = Schema.AccessMode.WRITE_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Informe a nova senha.")
        @Size(min = 8, message = "A nova senha deve ter pelo menos 8 caracteres.")
        @Maximo72Bytes
        String novaSenha) {

    /**
     * Evita expor as credenciais na representação textual do DTO.
     *
     * @return representação sem os valores das senhas
     * @since 2.0
     */
    @Override
    public String toString() {
        return "SenhaAlteracaoEntrada[senhaAtual=***, novaSenha=***]";
    }

    /**
     * Limita a senha ao tamanho aceito pelo BCrypt em bytes UTF-8.
     *
     * @author Luiz
     * @version 2.0
     * @since 05/12/2026
     */
    @Target({ElementType.FIELD, ElementType.RECORD_COMPONENT})
    @Retention(RetentionPolicy.RUNTIME)
    @Constraint(validatedBy = ValidadorMaximo72Bytes.class)
    public @interface Maximo72Bytes {

        /**
         * Define a mensagem usada quando a senha excede o limite em bytes.
         *
         * @return mensagem de violação da restrição
         * @since 2.0
         */
        String message() default "A nova senha deve ter no máximo 72 bytes em UTF-8.";

        /**
         * Define os grupos de validação aos quais a restrição pertence.
         *
         * @return grupos de validação
         * @since 2.0
         */
        Class<?>[] groups() default {};

        /**
         * Define metadados adicionais da restrição de validação.
         *
         * @return metadados da restrição
         * @since 2.0
         */
        Class<? extends Payload>[] payload() default {};
    }

    /**
     * Confere o tamanho em bytes sem alterar a senha informada.
     *
     * @author Luiz
     * @version 2.0
     * @since 05/12/2026
     */
    public static final class ValidadorMaximo72Bytes implements ConstraintValidator<Maximo72Bytes, String> {

        /**
         * Valida o limite de bytes; a obrigatoriedade é tratada por NotBlank.
         *
         * @param valor senha informada
         * @param contexto contexto da validação
         * @return true quando o valor é nulo ou tem até 72 bytes
         * @since 2.0
         */
        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            return valor == null || valor.getBytes(StandardCharsets.UTF_8).length <= 72;
        }
    }
}
