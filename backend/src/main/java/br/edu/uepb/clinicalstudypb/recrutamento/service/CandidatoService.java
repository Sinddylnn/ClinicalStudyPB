package br.edu.uepb.clinicalstudypb.recrutamento.service;

import br.edu.uepb.clinicalstudypb.compartilhado.erro.ConflitoException;
import br.edu.uepb.clinicalstudypb.compartilhado.erro.RegraNegocioException;
import br.edu.uepb.clinicalstudypb.compartilhado.seguranca.UsuarioAutenticado;
import br.edu.uepb.clinicalstudypb.estudos.EstadoEstudo;
import br.edu.uepb.clinicalstudypb.estudos.Estudo;
import br.edu.uepb.clinicalstudypb.estudos.repository.EstudoRepository;
import br.edu.uepb.clinicalstudypb.recrutamento.Candidato;
import br.edu.uepb.clinicalstudypb.recrutamento.api.CandidatoCadastroEntrada;
import br.edu.uepb.clinicalstudypb.recrutamento.api.CandidatoResposta;
import br.edu.uepb.clinicalstudypb.recrutamento.repository.CandidatoRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// <-------------------GESTÃO DE CANDIDATOS------------------->
/**
 * Implementa o cadastro e a consulta de candidatos dos estudos.
 *
 * @author Luiz
 * @version 1.0
 * @since 04/11/2026
 */
@Service
public class CandidatoService {

    private final EstudoRepository estudos;
    private final CandidatoRepository candidatos;

    /**
     * Inicializa o serviço com os repositórios de estudos e candidatos.
     *
     * @param estudos repositório para localizar e bloquear estudos
     * @param candidatos repositório para consultar e persistir candidatos
     */
    public CandidatoService(
            EstudoRepository estudos,
            CandidatoRepository candidatos) {

        this.estudos = estudos;
        this.candidatos = candidatos;
    }

    // <-------------------CADASTRO------------------->

    /**
     * Cadastra um candidato em estudo em recrutamento, validando vínculo e e-mail.
     *
     * @param estudoId identificador do estudo
     * @param entrada nome e e-mail do candidato a cadastrar
     * @param autenticado coordenador vinculado ao estudo
     * @return dados do candidato criado com as situações iniciais de elegibilidade e consentimento
     * @throws ResponseStatusException se o estudo não existir ou não estiver vinculado ao coordenador
     * @throws RegraNegocioException se o estudo não estiver em recrutamento
     * @throws ConflitoException se o e-mail já estiver cadastrado no estudo
     * @since 1.0
     */
    @Transactional
    public CandidatoResposta cadastrar(
            Long estudoId,
            CandidatoCadastroEntrada entrada,
            UsuarioAutenticado autenticado) {

        Estudo estudo = estudos
                .bloquearPorIdECoordenadorId(estudoId, autenticado.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Estudo não encontrado."
                ));

        // O cadastro só é permitido durante o recrutamento.
        if (estudo.getEstado() != EstadoEstudo.RECRUTAMENTO) {
            throw new RegraNegocioException(
                    "ESTADO_INVALIDO",
                    "Só é possível cadastrar candidatos em estudos em Recrutamento."
            );
        }

        // Impede repetir o mesmo e-mail no estudo.
        if (candidatos.existsByEstudoIdAndEmailIgnoreCase(
                estudoId,
                entrada.email())) {

            throw new ConflitoException(
                    "EMAIL_JA_CADASTRADO",
                    "Já existe um candidato com este e-mail neste estudo."
            );
        }

        Candidato candidato = new Candidato(
                estudo,
                entrada.nome(),
                entrada.email()
        );

        return CandidatoResposta.de(candidatos.save(candidato));
    }

    // <-------------------LISTAGEM------------------->

    /**
     * Lista os candidatos de um estudo autorizado ao usuário autenticado.
     *
     * @param estudoId identificador do estudo
     * @param autenticado pesquisador responsável ou coordenador vinculado
     * @return candidatos ordenados pelo identificador
     * @throws ResponseStatusException se o estudo não existir ou não estiver acessível ao usuário
     * @since 1.0
     */
    @Transactional(readOnly = true)
    public List<CandidatoResposta> listar(
            Long estudoId,
            UsuarioAutenticado autenticado) {

        consultarEstudoPermitido(estudoId, autenticado)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Estudo não encontrado."
                ));

        return candidatos.findByEstudoIdOrderByIdAsc(estudoId)
                .stream()
                .map(CandidatoResposta::de)
                .toList();
    }

    // <-------------------PERMISSÃO DE CONSULTA------------------->

    /**
     * Permite leitura ao pesquisador responsável ou ao coordenador vinculado.
     *
     * @param estudoId identificador do estudo
     * @param autenticado usuário que consulta o estudo
     * @return estudo quando o usuário for pesquisador responsável ou coordenador vinculado
     * @since 1.0
     */
    private java.util.Optional<Estudo> consultarEstudoPermitido(Long estudoId, UsuarioAutenticado autenticado) {
        return switch (autenticado.getPerfil()) {
            case PESQUISADOR -> estudos.findByIdAndResponsavelId(estudoId, autenticado.getId());
            case COORDENADOR -> estudos.findByIdAndCoordenadorId(estudoId, autenticado.getId());
            default -> java.util.Optional.empty();
        };
    }
}
