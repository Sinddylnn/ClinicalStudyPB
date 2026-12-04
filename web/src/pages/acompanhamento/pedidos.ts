// <-------------------PEDIDOS DO PARTICIPANTE (RF19 E RF20)------------------->
/** Limite da justificativa da recusa, depois de tirar os espaços das pontas. */
export const LIMITE_JUSTIFICATIVA_RECUSA = 500;

/** Motivo que o backend grava quando o pedido de retirada não tem motivo (RetiradaParticipanteService). */
export const MOTIVO_RETIRADA_VOLUNTARIA = 'Retirada voluntária solicitada pelo participante';

/** Mesma mensagem do backend para JUSTIFICATIVA_RECUSA_INVALIDA. */
export const MENSAGEM_JUSTIFICATIVA_INVALIDA = 'A justificativa deve ter entre 1 e 500 caracteres.';

/** Regra da justificativa no backend: de 1 a 500 caracteres depois de aparar. */
export function erroJustificativaRecusa(justificativa: string): string | undefined {
  const aparada = justificativa.trim();
  if (!aparada) return 'Informe a justificativa da recusa.';
  if (aparada.length > LIMITE_JUSTIFICATIVA_RECUSA) {
    return `A justificativa pode ter até ${LIMITE_JUSTIFICATIVA_RECUSA} caracteres.`;
  }
  return undefined;
}

/** Texto do contador de pedidos pendentes. */
export function textoPendentes(total: number): string {
  if (total === 0) return 'Nenhum pedido pendente';
  return total === 1 ? '1 pedido pendente' : `${total} pedidos pendentes`;
}
