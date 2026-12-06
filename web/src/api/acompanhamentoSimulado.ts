import type {
  CorrecaoVisita,
  CorrecaoVisitaRegistrada,
  HistoricoParticipacao,
  ItemHistoricoRetirada,
  Participacao,
  ResultadoAtividade,
  ServicoAcompanhamento,
  SituacaoFinal,
  SituacaoVisita,
  VisitaAgendada,
} from './acompanhamento';
import type { Estudo } from './estudos';
import type { SituacaoSolicitacao } from './pedidos';
import { ErroRequisicao } from './erros';
import { servicoEstudos, type ServicoEstudos } from './estudos';
import { servicoEstudosSimulado } from './estudosSimulado';
import { servicoProtocolo, type ServicoProtocolo } from './protocolo';
import { erroTextoResultado } from '../pages/acompanhamento/resultados';
import { diaRecife, hojeRecife } from '../pages/acompanhamento/agendamento';
import { MOTIVO_CANCELAMENTO_RETIRADA, erroMotivoRetirada } from '../pages/acompanhamento/retirada';
import {
  LIMITE_TEXTO_VISITA,
  MENSAGENS_REGISTRO,
  apararMotivo,
  diaChegou,
  regraMotivo,
} from '../pages/acompanhamento/registroVisita';

// <-------------------SERVIÇO SIMULADO------------------->
// Guarda as participações, as visitas e os resultados em memória e responde como o rascunho do
// contrato: 404 para estudo fora da lista da sessão, participação de outro estudo ou visita de outra
// participação; 400 para texto inválido, visita não realizada, atividade de outra visita ou estudo
// encerrado; 409 para segundo resultado na mesma atividade. As atividades vêm do protocolo em uso.
// O agendamento e o reagendamento seguem as regras e os códigos do PR #41 (VisitaAgendadaService); o
// registro e a correção da situação das visitas, os do PR #46 (RF13).
// Os pedidos de reagendamento e de retirada (RF19 e RF20) ficam na mesma memória e são respondidos pelo
// serviço de pedidos simulado (pedidosSimulado.ts).
// Os dados são fictícios e voltam ao estado inicial ao recarregar a página.
const ATRASO_MS = 300;

// Estudo "Acompanhamento de hábitos" dos estudos simulados; Maria Souza é a candidata incluída
const ESTUDO_ACOMPANHAMENTO = 3;
export const ID_COORDENADOR = 3;
const NOME_COORDENADOR = 'Carlos Coordenador';

/** Visita como fica guardada: a resposta do contrato, os resultados e as correções. */
export type VisitaSimulada = Omit<VisitaAgendada, 'participacaoId'> & {
  registradoPorNome?: string;
  resultados: ResultadoAtividade[];
  correcoes: CorrecaoVisita[];
};

/** Participação como fica guardada: o estudo dela, as visitas e a retirada, quando houver. */
export type ParticipacaoSimulada = Participacao & {
  estudoId: number;
  visitas: VisitaSimulada[];
  retirada?: ItemHistoricoRetirada;
};

/** Pedido de reagendamento como fica guardado: os nomes vêm da participação e da visita. */
export type PedidoReagendamentoSimulado = {
  id: number;
  participacaoId: number;
  visitaAgendadaId: number;
  dataHoraOriginal: string;
  dataHoraDesejada: string;
  motivo: string | null;
  situacao: SituacaoSolicitacao;
  solicitadaEm: string;
  respondidaPorId: number | null;
  encerradaEm: string | null;
  dataHoraAprovada: string | null;
  justificativaRecusa: string | null;
};

/** Pedido de retirada voluntária como fica guardado. */
export type PedidoRetiradaSimulado = {
  id: number;
  participacaoId: number;
  motivo: string | null;
  situacao: SituacaoSolicitacao;
  solicitadaEm: string;
  respondidaPorId: number | null;
  encerradaEm: string | null;
};

/** Memória compartilhada pelos serviços simulados de acompanhamento e de pedidos. */
export type MemoriaAcompanhamento = {
  participacoes: ParticipacaoSimulada[];
  reagendamentos: PedidoReagendamentoSimulado[];
  retiradas: PedidoRetiradaSimulado[];
};

// Visitas do protocolo simulado do estudo 3 (IDs 3, 4 e 5): a inicial foi realizada e tem
// resultado; a de acompanhamento teve ausência, foi remarcada e realizada sem resultados, e há uma nova
// de acompanhamento com data passada ainda sem registro (permite "Realizada" e "Ausente"); a final
// ainda está agendada para dezembro (só permite "Cancelar")
export const PARTICIPACOES_INICIAIS: ParticipacaoSimulada[] = [
  {
    id: 1,
    estudoId: ESTUDO_ACOMPANHAMENTO,
    participanteId: 14,
    participanteNome: 'Maria Souza',
    dataInclusao: '2026-10-28T13:00:00Z',
    situacao: 'ATIVA',
    visitas: [
      {
        id: 1,
        visitaPrevistaId: 3,
        nomeVisita: 'Visita inicial',
        dataHora: '2026-10-30T12:00:00Z',
        situacao: 'REALIZADA',
        motivo: null,
        registradoPorId: ID_COORDENADOR,
        registradoPorNome: NOME_COORDENADOR,
        registradoEm: '2026-10-30T13:10:00Z',
        presencaConfirmadaEm: '2026-10-29T18:00:00Z',
        resultados: [
          {
            id: 1,
            visitaAgendadaId: 1,
            atividadePrevistaId: 3,
            descricaoAtividade: 'Registrar hábitos de sono, alimentação e atividade física.',
            texto: 'Dorme em média 7 horas e caminha 30 minutos por dia (dado fictício).',
            registradoPorId: ID_COORDENADOR,
            registradoEm: '2026-10-30T13:15:00Z',
            atualizadoPorId: null,
            atualizadoEm: null,
          },
        ],
        correcoes: [],
      },
      {
        id: 2,
        visitaPrevistaId: 4,
        nomeVisita: 'Visita de acompanhamento',
        dataHora: '2026-11-06T12:00:00Z',
        situacao: 'AUSENTE',
        motivo: 'Participante não compareceu.',
        registradoPorId: ID_COORDENADOR,
        registradoPorNome: NOME_COORDENADOR,
        registradoEm: '2026-11-06T15:00:00Z',
        presencaConfirmadaEm: null,
        resultados: [],
        correcoes: [],
      },
      {
        // Remarcada depois da ausência: realizada, ainda sem resultados
        id: 4,
        visitaPrevistaId: 4,
        nomeVisita: 'Visita de acompanhamento',
        dataHora: '2026-11-11T12:00:00Z',
        situacao: 'REALIZADA',
        motivo: null,
        registradoPorId: ID_COORDENADOR,
        registradoPorNome: NOME_COORDENADOR,
        registradoEm: '2026-11-11T13:00:00Z',
        presencaConfirmadaEm: null,
        resultados: [],
        correcoes: [],
      },
      {
        // Data já passada e ainda sem registro: a situação pode ser registrada
        id: 5,
        visitaPrevistaId: 4,
        nomeVisita: 'Visita de acompanhamento',
        dataHora: '2026-11-16T12:00:00Z',
        situacao: 'AGENDADA',
        motivo: null,
        registradoPorId: null,
        registradoEm: null,
        presencaConfirmadaEm: null,
        resultados: [],
        correcoes: [],
      },
      {
        id: 3,
        visitaPrevistaId: 5,
        nomeVisita: 'Visita final',
        dataHora: '2026-12-10T12:00:00Z',
        situacao: 'AGENDADA',
        motivo: null,
        registradoPorId: null,
        registradoEm: null,
        // Maria confirmou presença pelo aplicativo (fictício)
        presencaConfirmadaEm: '2026-12-05T17:30:00Z',
        resultados: [],
        correcoes: [],
      },
    ],
  },
  {
    // Pediu a retirada voluntária pelo aplicativo (RF20). Os IDs (participação 6, visitas 6 e 7) não
    // coincidem com os das participações fictícias dos testes
    id: 6,
    estudoId: ESTUDO_ACOMPANHAMENTO,
    participanteId: 15,
    participanteNome: 'João Pereira',
    dataInclusao: '2026-11-03T13:00:00Z',
    situacao: 'ATIVA',
    visitas: [
      {
        id: 6,
        visitaPrevistaId: 3,
        nomeVisita: 'Visita inicial',
        dataHora: '2026-11-05T12:00:00Z',
        situacao: 'REALIZADA',
        motivo: null,
        registradoPorId: ID_COORDENADOR,
        registradoPorNome: NOME_COORDENADOR,
        registradoEm: '2026-11-05T13:00:00Z',
        presencaConfirmadaEm: null,
        resultados: [],
        correcoes: [],
      },
      {
        id: 7,
        visitaPrevistaId: 4,
        nomeVisita: 'Visita de acompanhamento',
        dataHora: '2026-12-08T12:00:00Z',
        situacao: 'AGENDADA',
        motivo: null,
        registradoPorId: null,
        registradoEm: null,
        presencaConfirmadaEm: null,
        resultados: [],
        correcoes: [],
      },
    ],
  },
];

// Maria Souza pediu pelo aplicativo para mudar a "Visita final" de 10/12 às 09:00 para 12/12 às 14:00
export const REAGENDAMENTOS_INICIAIS: PedidoReagendamentoSimulado[] = [
  {
    id: 1,
    participacaoId: 1,
    visitaAgendadaId: 3,
    dataHoraOriginal: '2026-12-10T12:00:00Z',
    dataHoraDesejada: '2026-12-12T17:00:00Z',
    motivo: 'Consulta médica no mesmo horário (fictício).',
    situacao: 'PENDENTE',
    solicitadaEm: '2026-11-28T13:30:00Z',
    respondidaPorId: null,
    encerradaEm: null,
    dataHoraAprovada: null,
    justificativaRecusa: null,
  },
];

// João Pereira pediu a retirada voluntária pelo aplicativo
export const RETIRADAS_INICIAIS: PedidoRetiradaSimulado[] = [
  {
    id: 1,
    participacaoId: 6,
    motivo: 'Mudança de cidade (fictício).',
    situacao: 'PENDENTE',
    solicitadaEm: '2026-11-29T14:00:00Z',
    respondidaPorId: null,
    encerradaEm: null,
  },
];

export const aguardar = () => new Promise((resolver) => setTimeout(resolver, ATRASO_MS));

export const naoEncontrado = (mensagem: string) =>
  new ErroRequisicao(404, { codigo: 'RECURSO_NAO_ENCONTRADO', mensagem });

export const recusa = (codigo: string, mensagem: string) => new ErroRequisicao(400, { codigo, mensagem });

export const camposInvalidos = (errosCampos: Record<string, string>) =>
  new ErroRequisicao(400, { codigo: 'VALIDACAO_INVALIDA', mensagem: 'Confira os campos informados.', errosCampos });

/** Estudo em Recrutamento ou Execução: único caso em que se agenda ou reagenda (RF12). */
export const aceitaAgendamento = (estudo: Estudo) => estudo.estado === 'RECRUTAMENTO' || estudo.estado === 'EXECUCAO';

/** Mesma regra de validarData do backend: dia em Recife a partir de hoje e dentro do período do estudo. */
export function conferirData(estudo: Estudo, dataHora: string) {
  const dia = diaRecife(dataHora);
  if (dia < hojeRecife() || dia < estudo.dataInicio || dia > estudo.dataFim) {
    throw recusa('DATA_VISITA_INVALIDA', 'A data da visita está fora do período permitido.');
  }
}

// Cópia profunda: a tela nunca altera o que está guardado
export const copiar = <T>(valor: T): T => structuredClone(valor);

/** Instant do momento, como o backend grava (UTC, sem milissegundos). */
export const agoraInstant = () => new Date().toISOString().replace(/\.\d{3}Z$/, 'Z');

/** Cria a memória a partir de cópias dos dados iniciais. */
export function criarMemoriaAcompanhamento(
  participacoes: ParticipacaoSimulada[],
  reagendamentos: PedidoReagendamentoSimulado[] = [],
  retiradas: PedidoRetiradaSimulado[] = [],
): MemoriaAcompanhamento {
  return { participacoes: copiar(participacoes), reagendamentos: copiar(reagendamentos), retiradas: copiar(retiradas) };
}

/**
 * Retirada do RF16, comum à retirada direta e à conclusão do pedido (efetivarRetirada do backend):
 * marca a participação como retirada, cancela as visitas ainda agendadas, conclui o pedido de retirada
 * pendente e cancela, sem responsável, os pedidos de reagendamento pendentes da participação.
 * Quem chama confere antes o estado do estudo e a retirada repetida.
 */
export function efetivarRetirada(
  memoria: MemoriaAcompanhamento,
  participacao: ParticipacaoSimulada,
  motivo: string,
  agora: string,
) {
  for (const visita of participacao.visitas.filter((v) => v.situacao === 'AGENDADA')) {
    visita.situacao = 'CANCELADA';
    visita.motivo = MOTIVO_CANCELAMENTO_RETIRADA;
    visita.registradoPorId = ID_COORDENADOR;
    visita.registradoPorNome = NOME_COORDENADOR;
    visita.registradoEm = agora;
  }
  participacao.situacao = 'RETIRADA';
  participacao.dataRetirada = agora;
  participacao.retirada = {
    tipo: 'RETIRADA',
    dataRetirada: agora,
    motivo,
    retiradaPorId: ID_COORDENADOR,
    retiradaPorNome: NOME_COORDENADOR,
  };
  for (const pedido of memoria.retiradas) {
    if (pedido.participacaoId === participacao.id && pedido.situacao === 'PENDENTE') {
      pedido.situacao = 'CONCLUIDA';
      pedido.respondidaPorId = ID_COORDENADOR;
      pedido.encerradaEm = agora;
    }
  }
  for (const pedido of memoria.reagendamentos) {
    if (pedido.participacaoId === participacao.id && pedido.situacao === 'PENDENTE') {
      pedido.situacao = 'CANCELADA';
      pedido.encerradaEm = agora;
    }
  }
}

/**
 * Cria o serviço sobre as mesmas fontes de estudos e protocolo que as telas usam, como o de
 * candidatos: assim o "não encontrado", o estado do estudo e as atividades seguem o serviço em uso.
 */
export function criarServicoAcompanhamentoSimulado(
  estudos: ServicoEstudos,
  iniciais: ParticipacaoSimulada[] | MemoriaAcompanhamento,
  protocolo: ServicoProtocolo = servicoProtocolo,
): ServicoAcompanhamento {
  // Uma lista vira memória própria, sem pedidos; uma memória é compartilhada com o serviço de pedidos
  const memoria = Array.isArray(iniciais) ? criarMemoriaAcompanhamento(iniciais) : iniciais;
  const { participacoes } = memoria;
  let proximaVisita = Math.max(0, ...participacoes.flatMap((p) => p.visitas.map((v) => v.id))) + 1;
  let proximoResultado = Math.max(0, ...participacoes.flatMap((p) => p.visitas.flatMap((v) => v.resultados.map((r) => r.id)))) + 1;
  let proximaCorrecao =
    Math.max(0, ...participacoes.flatMap((p) => p.visitas.flatMap((v) => v.correcoes.map((c) => c.id ?? 0)))) + 1;

  async function buscarEstudo(estudoId: number) {
    const estudo = (await estudos.listar()).find((e) => e.id === estudoId);
    if (!estudo) throw naoEncontrado('Estudo não encontrado.');
    return estudo;
  }

  async function buscarParticipacao(estudoId: number, participacaoId: number) {
    const estudo = await buscarEstudo(estudoId);
    const participacao = participacoes.find((p) => p.estudoId === estudoId && p.id === participacaoId);
    if (!participacao) throw naoEncontrado('Participação não encontrada.');
    return { estudo, participacao };
  }

  async function buscarVisita(estudoId: number, participacaoId: number, visitaAgendadaId: number) {
    const { estudo, participacao } = await buscarParticipacao(estudoId, participacaoId);
    const visita = participacao.visitas.find((v) => v.id === visitaAgendadaId);
    if (!visita) throw naoEncontrado('Visita não encontrada.');
    return { estudo, participacao, visita };
  }

  // Mesma ordem prevista para o backend: texto (@Valid), estudo encerrado e depois a visita
  async function conferirEscrita(estudoId: number, participacaoId: number, visitaAgendadaId: number, texto: string) {
    const erroTexto = erroTextoResultado(texto);
    if (erroTexto) {
      throw new ErroRequisicao(400, {
        codigo: 'VALIDACAO_INVALIDA',
        mensagem: 'Confira os campos informados.',
        errosCampos: { texto: erroTexto },
      });
    }
    const encontrada = await buscarVisita(estudoId, participacaoId, visitaAgendadaId);
    if (encontrada.estudo.estado === 'ENCERRADO') {
      throw recusa('ESTADO_ESTUDO_INVALIDO', 'Não é permitido alterar resultados de um estudo encerrado.');
    }
    // Depois da retirada, o vínculo não aceita novas ações (modelagem, seção 3.5)
    if (encontrada.participacao.situacao === 'RETIRADA') {
      throw recusa('PARTICIPACAO_INVALIDA', 'Não é possível alterar resultados de participante retirado.');
    }
    if (encontrada.visita.situacao !== 'REALIZADA') {
      throw recusa('RESULTADO_INVALIDO', 'Só é possível registrar resultados em visita realizada.');
    }
    return encontrada;
  }

  // Regras do motivo e do dia, comuns ao registro e à correção, na ordem do backend: cancelamento sem
  // motivo, realização ou ausência antes do dia da visita e realização com motivo
  function conferirMotivoEData(situacao: SituacaoFinal, motivo: string | null, dataHora: string) {
    if (regraMotivo(situacao) === 'obrigatorio' && !motivo) {
      throw recusa('VALIDACAO_INVALIDA', MENSAGENS_REGISTRO.motivoObrigatorio);
    }
    if (situacao !== 'CANCELADA' && !diaChegou(dataHora, hojeRecife())) {
      throw recusa('TRANSICAO_VISITA_INVALIDA', MENSAGENS_REGISTRO.visitaFutura);
    }
    if (regraMotivo(situacao) === 'proibido' && motivo) {
      throw recusa('VALIDACAO_INVALIDA', MENSAGENS_REGISTRO.motivoProibido);
    }
  }

  // Grava a situação como o backend: o último registro ou correção prevalece
  function registrar(visita: VisitaSimulada, situacao: SituacaoFinal, motivo: string | null, agora: string) {
    visita.situacao = situacao;
    visita.motivo = motivo;
    visita.registradoPorId = ID_COORDENADOR;
    visita.registradoPorNome = NOME_COORDENADOR;
    visita.registradoEm = agora;
  }

  const paraVisitaAgendada = (participacaoId: number, visita: VisitaSimulada): VisitaAgendada => ({
    id: visita.id,
    participacaoId,
    visitaPrevistaId: visita.visitaPrevistaId,
    nomeVisita: visita.nomeVisita,
    dataHora: visita.dataHora,
    situacao: visita.situacao,
    motivo: visita.motivo,
    registradoPorId: visita.registradoPorId,
    registradoEm: visita.registradoEm,
    presencaConfirmadaEm: visita.presencaConfirmadaEm,
  });

  return {
    async listarParticipacoes(estudoId) {
      await aguardar();
      await buscarEstudo(estudoId);
      return participacoes
        .filter((p) => p.estudoId === estudoId)
        .map(
          (p): Participacao => ({
            id: p.id,
            participanteId: p.participanteId,
            participanteNome: p.participanteNome,
            dataInclusao: p.dataInclusao,
            situacao: p.situacao,
            dataRetirada: p.dataRetirada ?? null,
          }),
        );
    },

    async obterHistorico(estudoId, participacaoId): Promise<HistoricoParticipacao> {
      await aguardar();
      const { participacao } = await buscarParticipacao(estudoId, participacaoId);
      const visitas = participacao.visitas.map((v) => ({
        tipo: 'VISITA' as const,
        visitaAgendadaId: v.id,
        nomeVisita: v.nomeVisita,
        dataHora: v.dataHora,
        situacao: v.situacao,
        motivo: v.motivo,
        registradoPorId: v.registradoPorId,
        registradoPorNome: v.registradoPorNome ?? null,
        registradoEm: v.registradoEm,
        presencaConfirmadaEm: v.presencaConfirmadaEm,
        resultados: v.resultados.map((r) => ({
          atividadePrevistaId: r.atividadePrevistaId,
          descricaoAtividade: r.descricaoAtividade,
          texto: r.texto,
        })),
        correcoes: copiar(v.correcoes),
      }));
      return { participacaoId, itens: [...visitas, ...(participacao.retirada ? [copiar(participacao.retirada)] : [])] };
    },

    async listarVisitas(estudoId, participacaoId) {
      await aguardar();
      const { participacao } = await buscarParticipacao(estudoId, participacaoId);
      return participacao.visitas.map((v) => ({
        id: v.id,
        nomeVisita: v.nomeVisita,
        dataHora: v.dataHora,
        situacao: v.situacao,
        motivo: v.motivo,
        presencaConfirmadaEm: v.presencaConfirmadaEm,
        possuiResultados: v.resultados.length > 0,
      }));
    },

    // Mesma ordem do backend: campos (@Valid), estudo, estado, participação, retirada, visita prevista,
    // data e agendamento pendente repetido
    async agendarVisita(estudoId, participacaoId, { visitaPrevistaId, dataHora }) {
      await aguardar();
      const errosCampos: Record<string, string> = {};
      if (visitaPrevistaId === null || visitaPrevistaId === undefined) {
        errosCampos.visitaPrevistaId = 'Informe a visita prevista.';
      } else if (!(visitaPrevistaId > 0)) {
        errosCampos.visitaPrevistaId = 'A visita prevista deve ser válida.';
      }
      if (!dataHora) errosCampos.dataHora = 'Informe a data e hora da visita.';
      if (Object.keys(errosCampos).length > 0) throw camposInvalidos(errosCampos);

      const estudo = await buscarEstudo(estudoId);
      if (!aceitaAgendamento(estudo)) {
        throw recusa('ESTADO_ESTUDO_INVALIDO', 'O estudo não permite agendamento de visitas.');
      }
      const { participacao } = await buscarParticipacao(estudoId, participacaoId);
      if (participacao.situacao !== 'ATIVA') {
        throw recusa('PARTICIPACAO_INVALIDA', 'Não é possível agendar visita para participante retirado.');
      }
      const prevista = (await protocolo.obter(estudoId)).visitas.find((v) => v.id === visitaPrevistaId);
      if (!prevista) throw naoEncontrado('Visita prevista não encontrada.');
      conferirData(estudo, dataHora);
      if (participacao.visitas.some((v) => v.visitaPrevistaId === visitaPrevistaId && v.situacao === 'AGENDADA')) {
        throw new ErroRequisicao(409, {
          codigo: 'VISITA_JA_AGENDADA',
          mensagem: 'Já existe um agendamento pendente para essa visita.',
        });
      }

      const visita: VisitaSimulada = {
        id: proximaVisita++,
        visitaPrevistaId,
        nomeVisita: prevista.nome,
        dataHora,
        situacao: 'AGENDADA',
        motivo: null,
        registradoPorId: null,
        registradoEm: null,
        presencaConfirmadaEm: null,
        resultados: [],
        correcoes: [],
      };
      participacao.visitas.push(visita);
      return paraVisitaAgendada(participacaoId, visita);
    },

    // Mesma ordem do backend: campos, estudo, estado, visita da participação, retirada, situação e data.
    // Não há 409: a visita continua com o mesmo ID e a mesma visita prevista
    async reagendarVisita(estudoId, participacaoId, visitaAgendadaId, { dataHora }) {
      await aguardar();
      if (!dataHora) throw camposInvalidos({ dataHora: 'Informe a nova data e hora.' });

      const estudo = await buscarEstudo(estudoId);
      if (!aceitaAgendamento(estudo)) {
        throw recusa('ESTADO_ESTUDO_INVALIDO', 'O estudo não permite reagendamento de visitas.');
      }
      const { participacao, visita } = await buscarVisita(estudoId, participacaoId, visitaAgendadaId);
      if (participacao.situacao !== 'ATIVA') {
        throw recusa('PARTICIPACAO_INVALIDA', 'Não é possível reagendar visita de participante retirado.');
      }
      if (visita.situacao !== 'AGENDADA') {
        throw recusa('TRANSICAO_VISITA_INVALIDA', 'Apenas visitas agendadas podem ser reagendadas.');
      }
      conferirData(estudo, dataHora);
      // Como o backend: a confirmação de presença valia para a data antiga
      if (visita.dataHora !== dataHora) visita.presencaConfirmadaEm = null;
      visita.dataHora = dataHora;
      return paraVisitaAgendada(participacaoId, visita);
    },

    // Mesma ordem do backend: campos (@Valid), estudo, estado, visita da participação, retirada, situação
    // atual, situação pedida, motivo do cancelamento, dia da visita e motivo da realização
    async registrarSituacao(estudoId, participacaoId, visitaAgendadaId, { situacao, motivo }) {
      await aguardar();
      const motivoAparado = apararMotivo(motivo);
      const errosCampos: Record<string, string> = {};
      if (!situacao) errosCampos.situacao = 'Informe a situação da visita.';
      if (motivoAparado && motivoAparado.length > LIMITE_TEXTO_VISITA) errosCampos.motivo = MENSAGENS_REGISTRO.motivoLongo;
      if (Object.keys(errosCampos).length > 0) throw camposInvalidos(errosCampos);

      const estudo = await buscarEstudo(estudoId);
      if (!aceitaAgendamento(estudo)) {
        throw recusa('ESTADO_ESTUDO_INVALIDO', 'O estudo não permite registrar visitas.');
      }
      const { participacao, visita } = await buscarVisita(estudoId, participacaoId, visitaAgendadaId);
      if (participacao.situacao !== 'ATIVA') {
        throw recusa('PARTICIPACAO_INVALIDA', 'Não é possível registrar visita de participante retirado.');
      }
      if (visita.situacao !== 'AGENDADA') {
        throw recusa('TRANSICAO_VISITA_INVALIDA', 'Apenas visitas agendadas podem ser registradas.');
      }
      // O backend recebe qualquer SituacaoVisita: AGENDADA não é situação final
      if ((situacao as SituacaoVisita) === 'AGENDADA') {
        throw recusa('TRANSICAO_VISITA_INVALIDA', 'Informe uma situação final válida.');
      }
      conferirMotivoEData(situacao, motivoAparado, visita.dataHora);

      registrar(visita, situacao, motivoAparado, agoraInstant());
      return paraVisitaAgendada(participacaoId, visita);
    },

    // Mesma ordem do backend: campos (@Valid), estudo, estado, visita da participação, retirada, transição,
    // motivo, dia da visita e, por último, resultados registrados (CORRECAO_BLOQUEADA). O motivo anterior
    // fica guardado na correção, que aparece no histórico
    async corrigirSituacao(estudoId, participacaoId, visitaAgendadaId, { situacao, justificativa, motivo }) {
      await aguardar();
      const motivoAparado = apararMotivo(motivo);
      const justificativaAparada = justificativa?.trim() ?? '';
      const errosCampos: Record<string, string> = {};
      if (!situacao) errosCampos.situacao = 'Informe a nova situação.';
      if (!justificativaAparada) {
        errosCampos.justificativa = MENSAGENS_REGISTRO.justificativaVazia;
      } else if (justificativaAparada.length > LIMITE_TEXTO_VISITA) {
        errosCampos.justificativa = MENSAGENS_REGISTRO.justificativaLonga;
      }
      if (motivoAparado && motivoAparado.length > LIMITE_TEXTO_VISITA) errosCampos.motivo = MENSAGENS_REGISTRO.motivoLongo;
      if (Object.keys(errosCampos).length > 0) throw camposInvalidos(errosCampos);

      const estudo = await buscarEstudo(estudoId);
      if (!aceitaAgendamento(estudo)) {
        throw recusa('ESTADO_ESTUDO_INVALIDO', 'O estudo não permite corrigir visitas.');
      }
      const { participacao, visita } = await buscarVisita(estudoId, participacaoId, visitaAgendadaId);
      if (participacao.situacao !== 'ATIVA') {
        throw recusa('PARTICIPACAO_INVALIDA', 'Não é possível corrigir visita de participante retirado.');
      }
      const anterior = visita.situacao;
      if (anterior === 'AGENDADA' || (situacao as SituacaoVisita) === 'AGENDADA' || situacao === anterior) {
        throw recusa('TRANSICAO_VISITA_INVALIDA', 'A correção deve alterar uma situação final para outra.');
      }
      conferirMotivoEData(situacao, motivoAparado, visita.dataHora);
      if (visita.resultados.length > 0) {
        throw recusa('CORRECAO_BLOQUEADA', 'A visita possui resultados registrados.');
      }

      const agora = agoraInstant();
      const correcao: CorrecaoVisitaRegistrada = {
        id: proximaCorrecao++,
        visitaAgendadaId,
        situacaoAnterior: anterior,
        situacaoNova: situacao,
        justificativa: justificativaAparada,
        corrigidaPorId: ID_COORDENADOR,
        corrigidaEm: agora,
      };
      visita.correcoes.push({
        id: correcao.id,
        situacaoAnterior: anterior,
        situacaoNova: situacao,
        justificativa: justificativaAparada,
        corrigidaPorId: ID_COORDENADOR,
        corrigidaPorNome: NOME_COORDENADOR,
        corrigidaEm: agora,
        motivoAnterior: visita.motivo,
        motivoNovo: motivoAparado,
      });
      registrar(visita, situacao, motivoAparado, agora);
      return correcao;
    },

    async obterVisita(estudoId, participacaoId, visitaAgendadaId) {
      await aguardar();
      const { visita } = await buscarVisita(estudoId, participacaoId, visitaAgendadaId);
      return paraVisitaAgendada(participacaoId, visita);
    },

    async listarResultados(estudoId, participacaoId, visitaAgendadaId) {
      await aguardar();
      const { visita } = await buscarVisita(estudoId, participacaoId, visitaAgendadaId);
      return copiar(visita.resultados);
    },

    async registrarResultado(estudoId, participacaoId, visitaAgendadaId, { atividadePrevistaId, texto }) {
      await aguardar();
      const { visita } = await conferirEscrita(estudoId, participacaoId, visitaAgendadaId, texto);
      const prevista = (await protocolo.obter(estudoId)).visitas.find((v) => v.id === visita.visitaPrevistaId);
      const atividade = prevista?.atividades.find((a) => a.id === atividadePrevistaId);
      if (!atividade) {
        throw recusa('RESULTADO_INVALIDO', 'A atividade não pertence à visita prevista desta visita.');
      }
      if (visita.resultados.some((r) => r.atividadePrevistaId === atividadePrevistaId)) {
        throw new ErroRequisicao(409, {
          codigo: 'RESULTADO_JA_REGISTRADO',
          mensagem: 'Já existe resultado para esta atividade nesta visita.',
        });
      }
      const resultado: ResultadoAtividade = {
        id: proximoResultado++,
        visitaAgendadaId,
        atividadePrevistaId,
        descricaoAtividade: atividade.descricao,
        texto: texto.trim(),
        registradoPorId: ID_COORDENADOR,
        registradoEm: agoraInstant(),
        atualizadoPorId: null,
        atualizadoEm: null,
      };
      visita.resultados.push(resultado);
      return copiar(resultado);
    },

    async editarResultado(estudoId, participacaoId, visitaAgendadaId, resultadoId, texto) {
      await aguardar();
      const { visita } = await conferirEscrita(estudoId, participacaoId, visitaAgendadaId, texto);
      const resultado = visita.resultados.find((r) => r.id === resultadoId);
      if (!resultado) throw naoEncontrado('Resultado não encontrado.');
      resultado.texto = texto.trim();
      resultado.atualizadoPorId = ID_COORDENADOR;
      resultado.atualizadoEm = agoraInstant();
      return copiar(resultado);
    },

    // Ordem prevista para o backend: motivo (@Valid), estudo, estado, participação e retirada repetida.
    // Marca a participação como retirada e cancela as visitas ainda agendadas; o resto fica no histórico
    async retirarParticipante(estudoId, participacaoId, { motivo }) {
      await aguardar();
      const erroMotivo = erroMotivoRetirada(motivo);
      if (erroMotivo) throw camposInvalidos({ motivo: erroMotivo });

      const estudo = await buscarEstudo(estudoId);
      if (!aceitaAgendamento(estudo)) {
        throw recusa('ESTADO_ESTUDO_INVALIDO', 'O estudo não permite retirada de participantes.');
      }
      const { participacao } = await buscarParticipacao(estudoId, participacaoId);
      if (participacao.situacao === 'RETIRADA') {
        // Mesmo código e mensagem do backend (PR #48)
        throw recusa('PARTICIPACAO_JA_RETIRADA', 'A participação já foi retirada.');
      }

      const agora = agoraInstant();
      const motivoAparado = motivo.trim();
      efetivarRetirada(memoria, participacao, motivoAparado, agora);
      return {
        participacaoId,
        situacao: 'RETIRADA',
        dataRetirada: agora,
        motivoRetirada: motivoAparado,
        retiradaPorId: ID_COORDENADOR,
      };
    },
  };
}

// Com estudos reais, as participações fictícias cairiam em estudos reais de mesmo id: começa vazio
const simulados = servicoEstudos === servicoEstudosSimulado;

/** Memória usada pelas telas, compartilhada com servicoPedidosSimulado. */
export const memoriaAcompanhamentoSimulada = simulados
  ? criarMemoriaAcompanhamento(PARTICIPACOES_INICIAIS, REAGENDAMENTOS_INICIAIS, RETIRADAS_INICIAIS)
  : criarMemoriaAcompanhamento([]);

export const servicoAcompanhamentoSimulado = criarServicoAcompanhamentoSimulado(
  servicoEstudos,
  memoriaAcompanhamentoSimulada,
);
