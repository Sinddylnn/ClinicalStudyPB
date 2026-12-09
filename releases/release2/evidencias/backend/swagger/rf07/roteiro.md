# RF07: bloqueio do encerramento com solicitação pendente

## 1. Objetivo

Validar, pela API, que o pesquisador responsável não encerra um estudo em Execução enquanto houver pedido de reagendamento ou de retirada voluntária `PENDENTE`, e que o encerramento volta a ser permitido depois que o pedido é resolvido. A regra foi acrescentada ao RF07 na task 4058 e é verificada antes da regra das visitas agendadas.

## 2. Pré-requisitos

- Backend em execução e banco PostgreSQL 17.11 descartável, recém-criado (`docker compose down -v`), com as migrations V1 a V14 aplicadas.
- Contas demonstrativas da V4 (pesquisador, coordenador e participante) e estudo 1, "Estudo de Acompanhamento Cardiovascular", em Execução, com uma participação `ATIVA` e uma solicitação de retirada `PENDENTE`. A V4 cria o estudo em `PLANEJAMENTO`; prepare o estado e a participação antes de executar este roteiro.
- Sessões separadas por perfil. A cada troca de perfil: `POST /auth/logout`, `GET /auth/csrf` e `POST /auth/login`, com o token no cabeçalho `X-CSRF-TOKEN` nas operações `POST` e `PATCH`.
- Swagger UI em `http://localhost:8080/swagger-ui.html`.

## 3. Dados de teste

| Dado                        | Valor                                                                                                   |
| --------------------------- | ------------------------------------------------------------------------------------------------------- |
| Estudo                      | Estudo 1, "Estudo de Acompanhamento Cardiovascular", criado pela V4. |
| Perfil que encerra          | `PESQUISADOR` responsável pelo estudo                                                                   |
| Perfil que conclui o pedido | `COORDENADOR` vinculado ao estudo                                                                       |
| Perfil que pede a retirada  | `PARTICIPANTE` demonstrativo da V4                                                                      |

Não registrar senha, cookie de sessão ou token CSRF neste arquivo nem nas capturas. Todos os dados são fictícios.

> O encerramento é irreversível. Execute este roteiro por último em um banco descartável. O cenário 1 não altera o estado do estudo. O cenário 2 encerra o estudo.

## 4. Cenários executados

### Preparação: pedido de retirada pendente

- Perfil: PARTICIPANTE.
- Endpoint: `POST /participante/estudos/1/retirada-solicitacoes`.
- Resultado : HTTP 201, com `situacao` igual a `PENDENTE`.

Corpo enviado:

```json
{
  "motivo": "Mudança de cidade (partiu SP!)"
}
```

### 1. 01-rf07-encerramento-erro-solicitacao-pendente

- Perfil: PESQUISADOR.
- Endpoint: `PATCH /estudos/{estudoId}/estado`.
- Resultado esperado: HTTP 400 / `SOLICITACOES_PENDENTES`.
- Resultado obtido: HTTP 400, conforme a captura.

Corpo enviado:

```json
{
  "estado": "ENCERRADO",
  "justificativaEncerramento": "Estudo não recebeu verba."
}
```

Resposta:
```json
{
  "codigo": "SOLICITACOES_PENDENTES",
  "mensagem": "O estudo possui 0 pedido(s) de reagendamento e 1 pedido(s) de retirada pendente(s)."
}
```

**Evidência:** 

![01-rf07-encerramento-erro-solicitacao-pendente.png](01-rf07-encerramento-erro-solicitacao-pendente.png)

[ver captura do erro de encerramento com solicitação pendente](01-rf07-encerramento-erro-solicitacao-pendente.png)

### Preparação: conclusão do pedido pelo coordenador

- Perfil: COORDENADOR.
- Endpoint: `POST /estudos/{estudoId}/solicitacoes-retirada/{solicitacaoId}/conclusao`, sem corpo, como no cenário 3 do [roteiro do RF20](../rf20/roteiro.md).
- Resultado esperado: HTTP 200, com `situacao` igual a `CONCLUIDA`. A retirada do RF16 cancela as visitas `AGENDADA` da participação.

Opcional, para registrar a data da retirada no RF17: com o PARTICIPANTE, `GET /participante/estudos` deve mostrar `situacaoParticipacao` igual a `RETIRADA` e `dataRetirada` preenchida (captura do cenário 3 do [roteiro do RF17](../rf17/roteiro.md)).

### 2. 02-rf07-encerramento-sucesso

- Perfil: PESQUISADOR.
- Endpoint: `PATCH /estudos/{estudoId}/estado`.
- Resultado esperado: HTTP 200, com `estado` igual a `ENCERRADO`, pois não restam pedidos pendentes nem visitas agendadas.
- Resultado obtido: HTTP 200, conforme a captura.

Corpo enviado:

```json
{
  "estado": "ENCERRADO",
  "justificativaEncerramento": "Estudo não recebeu verba."
}
```

**Evidência:** 
![02-rf07-encerramento-sucesso.png](02-rf07-encerramento-sucesso.png)

[ver captura do encerramento bem sucedido](02-rf07-encerramento-sucesso.png)

## 5. Testes automatizados

Classes que cobrem a regra:

- `EstudoControllerTest`
- `ParticipantePedidosPersistenciaIT`
- `ParticipantePedidosConcorrenciaIT`
- `DocumentacaoApiTest`

Execute dentro da pasta `backend`:

```bash
./mvnw "-Dtest=EstudoControllerTest,DocumentacaoApiTest" test
```

Os testes `*IT` exigem o banco de testes e as variáveis `CLINICALSTUDYPB_TEST_DB_*`:

```bash
./mvnw "-Dtest=ParticipantePedidosPersistenciaIT,ParticipantePedidosConcorrenciaIT" test
```

**Resultado esperado:** testes concluídos sem falhas e `BUILD SUCCESS`.

Evidência: [rf07-testes-spring.png](../../spring/rf07-testes-spring.png)
