import React from 'react';
import { fireEvent, render, screen } from '@testing-library/react-native';
import ConfirmarRetiradaModal from '../../components/ConfirmarRetiradaModal';

// Fontes não existem no ambiente de teste (mesmo mock dos outros testes)
jest.mock('expo-font', () => ({
  useFonts: () => [true, null],
  isLoaded: () => true,
  loadAsync: jest.fn(),
}));

async function montar(extra: Partial<React.ComponentProps<typeof ConfirmarRetiradaModal>> = {}) {
  const aoConfirmar = jest.fn();
  const aoCancelar = jest.fn();
  await render(
    <ConfirmarRetiradaModal
      titulo="Acompanhamento de hábitos"
      enviando={false}
      erro={null}
      aoConfirmar={aoConfirmar}
      aoCancelar={aoCancelar}
      {...extra}
    />
  );
  return { aoConfirmar, aoCancelar };
}

describe('Modal de confirmação da retirada', () => {
  it('mostra a pergunta, o título do estudo e o campo de motivo opcional', async () => {
    await montar();

    expect(screen.getByText('Solicitar retirada do estudo?')).toBeTruthy();
    expect(screen.getByText(/Acompanhamento de hábitos/)).toBeTruthy();
    expect(screen.getByText('Motivo (opcional)')).toBeTruthy();
    expect(screen.getByText('0/500')).toBeTruthy();
  });

  it('limita o motivo a 500 caracteres e atualiza o contador', async () => {
    await montar();
    const campo = screen.getByTestId('campo-motivo-retirada');

    expect(campo.props.maxLength).toBe(500);
    await fireEvent.changeText(campo, 'Sem tempo');
    expect(screen.getByText('9/500')).toBeTruthy();
  });

  it('confirma sem motivo enviando texto vazio', async () => {
    const { aoConfirmar } = await montar();

    await fireEvent.press(screen.getByTestId('botao-confirmar-retirada'));

    expect(aoConfirmar).toHaveBeenCalledWith('');
  });

  it('confirma com o motivo sem os espaços das pontas', async () => {
    const { aoConfirmar } = await montar();

    await fireEvent.changeText(screen.getByTestId('campo-motivo-retirada'), '  Mudei de cidade  ');
    await fireEvent.press(screen.getByTestId('botao-confirmar-retirada'));

    expect(aoConfirmar).toHaveBeenCalledWith('Mudei de cidade');
  });

  it('volta sem confirmar', async () => {
    const { aoConfirmar, aoCancelar } = await montar();

    await fireEvent.press(screen.getByTestId('botao-voltar-retirada'));

    expect(aoCancelar).toHaveBeenCalledTimes(1);
    expect(aoConfirmar).not.toHaveBeenCalled();
  });

  it('mostra o erro recebido', async () => {
    await montar({ erro: 'Já existe um pedido de retirada pendente para este estudo.' });

    expect(screen.getByTestId('erro-retirada')).toBeTruthy();
    expect(
      screen.getByText('Já existe um pedido de retirada pendente para este estudo.')
    ).toBeTruthy();
  });

  it('bloqueia os botões e o campo enquanto envia', async () => {
    const { aoConfirmar, aoCancelar } = await montar({ enviando: true });

    await fireEvent.press(screen.getByTestId('botao-confirmar-retirada'));
    await fireEvent.press(screen.getByTestId('botao-voltar-retirada'));

    expect(aoConfirmar).not.toHaveBeenCalled();
    expect(aoCancelar).not.toHaveBeenCalled();
    expect(screen.getByTestId('campo-motivo-retirada').props.editable).toBe(false);
  });
});