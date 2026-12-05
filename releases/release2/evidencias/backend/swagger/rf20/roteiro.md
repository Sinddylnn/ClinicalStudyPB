# RF20 — Retirada voluntária

## 1. Objetivo

Validar retirada voluntária na API e na suíte automatizada.

## 2. Pré-requisitos

- Backend em execução e banco PostgreSQL 17.11 descartável, com migrations V1–V13.
- Contas demonstrativas da V4 e estudo fictício da V13.
- Sessões separadas por perfil; CSRF válido nas operações POST.

## 3. Dados de teste

- Estudo: Estudo de Demonstração do Participante.
- Identificadores descobertos pela API durante a execução.
- As operações usam apenas dados fictícios.

## 4. Cenários executados

### 1. 01-rf20-pedido-sucesso

- Perfil: PARTICIPANTE.
- Endpoint: `POST /participante/estudos/3/retirada-solicitacoes`.
- Resultado esperado: HTTP 201.
- Resultado obtido: HTTP 201; verificações automatizadas aprovadas.

Corpo enviado:

```json
{
  "motivo": "Mudança fictícia de cidade"
}
```

Resposta observada:

```json
{
  "id": 1,
  "situacao": "PENDENTE",
  "motivo": "Mudança fictícia de cidade",
  "solicitadaEm": "2026-12-04T22:08:56.966388600Z",
  "encerradaEm": null
}
```

Evidência: [01-rf20-pedido-sucesso.png](01-rf20-pedido-sucesso.png)

### 2. 02-rf20-pedido-erro-duplicado

- Perfil: PARTICIPANTE.
- Endpoint: `POST /participante/estudos/3/retirada-solicitacoes`.
- Resultado esperado: HTTP 409 / `SOLICITACAO_JA_PENDENTE`.
- Resultado obtido: HTTP 409; verificações automatizadas aprovadas.

Corpo enviado:

```json
{
  "motivo": "Mudança fictícia de cidade"
}
```

Resposta observada:

```json
{
  "codigo": "SOLICITACAO_JA_PENDENTE",
  "mensagem": "Já existe um pedido de retirada pendente para esta participação."
}
```

Evidência: [02-rf20-pedido-erro-duplicado.png](02-rf20-pedido-erro-duplicado.png)

### 3. 03-rf20-conclusao-sucesso

- Perfil: COORDENADOR.
- Endpoint: `POST /estudos/3/solicitacoes-retirada/1/conclusao`.
- Resultado esperado: HTTP 200.
- Resultado obtido: HTTP 200; verificações automatizadas aprovadas.

Resposta observada:

```json
{
  "id": 1,
  "participacaoId": 1,
  "participanteId": 4,
  "participanteNome": "Participante Demo",
  "motivo": "Mudança fictícia de cidade",
  "situacao": "CONCLUIDA",
  "solicitadaEm": "2026-12-04T22:08:56.966389Z",
  "respondidaPorId": 3,
  "encerradaEm": "2026-12-04T22:09:07.612272800Z"
}
```

Evidência: [03-rf20-conclusao-sucesso.png](03-rf20-conclusao-sucesso.png)

### 4. 04-rf20-conclusao-erro

- Perfil: COORDENADOR.
- Endpoint: `POST /estudos/3/solicitacoes-retirada/1/conclusao`.
- Resultado esperado: HTTP 400 / `SOLICITACAO_NAO_PENDENTE`.
- Resultado obtido: HTTP 400; verificações automatizadas aprovadas.

Resposta observada:

```json
{
  "codigo": "SOLICITACAO_NAO_PENDENTE",
  "mensagem": "O pedido já foi concluído."
}
```

Evidência: [04-rf20-conclusao-erro.png](04-rf20-conclusao-erro.png)

## 5. Testes automatizados

Classes:

- `SolicitacaoRetiradaServiceTest`
- `SolicitacaoRetiradaParticipanteControllerTest`
- `SolicitacaoRetiradaControllerTest`
- `RetiradaParticipanteServiceTest`
- `RetiradaParticipanteControllerTest`
- `SolicitacaoRetiradaTest`
- `ParticipantePedidosPersistenciaIT`
- `ParticipantePedidosConcorrenciaIT`
- `AcompanhamentoPersistenciaIT`

Comando de execução (Windows):

```cmd
mvnw.cmd -B "-Dtest=SolicitacaoRetiradaServiceTest,SolicitacaoRetiradaParticipanteControllerTest,SolicitacaoRetiradaControllerTest,RetiradaParticipanteServiceTest,RetiradaParticipanteControllerTest,SolicitacaoRetiradaTest,ParticipantePedidosPersistenciaIT,ParticipantePedidosConcorrenciaIT,AcompanhamentoPersistenciaIT" test -Dstyle.color=always
```

| Classe | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| SolicitacaoRetiradaServiceTest | 19 | 0 | 0 | 0 |
| SolicitacaoRetiradaParticipanteControllerTest | 15 | 0 | 0 | 0 |
| SolicitacaoRetiradaControllerTest | 16 | 0 | 0 | 0 |
| RetiradaParticipanteServiceTest | 34 | 0 | 0 | 0 |
| RetiradaParticipanteControllerTest | 12 | 0 | 0 | 0 |
| SolicitacaoRetiradaTest | 4 | 0 | 0 | 0 |
| ParticipantePedidosPersistenciaIT | 13 | 0 | 0 | 0 |
| ParticipantePedidosConcorrenciaIT | 5 | 0 | 0 | 0 |
| AcompanhamentoPersistenciaIT | 28 | 0 | 0 | 0 |
| **Total** | 146 | 0 | 0 | 0 |

Resultado: 146 testes executados; 0 falhas, 0 erros e 0 ignorados.

Evidência: [execução Spring](../../spring/rf20-testes-spring.png).

## 6. Observações

Os cenários compartilham o estudo fictício em sequência. O print Spring é uma captura nativa do CMD ao final da execução Maven. O token CSRF é ocultado nos prints Swagger.
