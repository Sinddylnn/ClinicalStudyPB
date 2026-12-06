import { describe, expect, it } from 'vitest';
import { LIMITE_JUSTIFICATIVA_RECUSA, erroJustificativaRecusa, textoPendentes } from './pedidos';

// <-------------------TESTES DAS REGRAS DOS PEDIDOS------------------->
describe('erroJustificativaRecusa', () => {
  it('exige de 1 a 500 caracteres depois de aparar, como o backend', () => {
    expect(erroJustificativaRecusa('   ')).toBe('Informe a justificativa da recusa.');
    expect(erroJustificativaRecusa('a'.repeat(LIMITE_JUSTIFICATIVA_RECUSA + 1))).toBe(
      'A justificativa pode ter até 500 caracteres.',
    );
    expect(erroJustificativaRecusa(` ${'a'.repeat(LIMITE_JUSTIFICATIVA_RECUSA)} `)).toBeUndefined();
  });
});

describe('textoPendentes', () => {
  it('concorda com a quantidade', () => {
    expect(textoPendentes(0)).toBe('Nenhum pedido pendente');
    expect(textoPendentes(1)).toBe('1 pedido pendente');
    expect(textoPendentes(3)).toBe('3 pedidos pendentes');
  });
});
