# RF19 — Confirmação e reagendamento

## 1. Objetivo

Validar confirmação e reagendamento na API e na suíte automatizada.

## 2. Pré-requisitos

- Backend em execução e banco PostgreSQL 17.11 descartável, com migrations V1–V13.
- Contas demonstrativas da V4 e estudo fictício da V13.
- Sessões separadas por perfil; CSRF válido nas operações POST.

## 3. Dados de teste

- Estudo: Estudo de Demonstração do Participante.
- Identificadores descobertos pela API durante a execução.
- As operações usam apenas dados fictícios.

## 4. Cenários executados

### 1. 01-rf19-confirmacao-sucesso

- Perfil: PARTICIPANTE.
- Endpoint: `POST /participante/visitas/2/confirmacao`.
- Resultado esperado: HTTP 200.
- Resultado obtido: HTTP 200; verificações automatizadas aprovadas.

Resposta observada:

```json
{
  "visitaAgendadaId": 2,
  "estudoId": 3,
  "tituloEstudo": "Estudo de Demonstração do Participante",
  "nomeVisita": "Acompanhamento",
  "dataHora": "2027-01-03T12:00:00Z",
  "situacao": "AGENDADA",
  "presencaConfirmadaEm": "2026-12-04T22:08:23.215675200Z"
}
```

Evidência: [01-rf19-confirmacao-sucesso.png](01-rf19-confirmacao-sucesso.png)

### 2. 02-rf19-reagendamento-sucesso

- Perfil: PARTICIPANTE.
- Endpoint: `POST /participante/visitas/2/reagendamentos`.
- Resultado esperado: HTTP 201.
- Resultado obtido: HTTP 201; verificações automatizadas aprovadas.

Corpo enviado:

```json
{
  "dataHoraDesejada": "2027-01-04T12:00:00+00:00",
  "motivo": "Conflito de agenda fictício"
}
```

Resposta observada:

```json
{
  "id": 1,
  "situacao": "PENDENTE",
  "dataHoraOriginal": "2027-01-03T12:00:00Z",
  "dataHoraDesejada": "2027-01-04T12:00:00Z",
  "motivo": "Conflito de agenda fictício",
  "solicitadaEm": "2026-12-04T22:08:29.042849Z",
  "dataHoraAprovada": null,
  "justificativaRecusa": null,
  "encerradaEm": null
}
```

Evidência: [02-rf19-reagendamento-sucesso.png](02-rf19-reagendamento-sucesso.png)

### 3. 03-rf19-reagendamento-erro-duplicado

- Perfil: PARTICIPANTE.
- Endpoint: `POST /participante/visitas/2/reagendamentos`.
- Resultado esperado: HTTP 409 / `SOLICITACAO_JA_PENDENTE`.
- Resultado obtido: HTTP 409; verificações automatizadas aprovadas.

Corpo enviado:

```json
{
  "dataHoraDesejada": "2027-01-04T12:00:00+00:00",
  "motivo": "Conflito de agenda fictício"
}
```

Resposta observada:

```json
{
  "codigo": "SOLICITACAO_JA_PENDENTE",
  "mensagem": "Já existe um pedido de reagendamento pendente para esta visita."
}
```

Evidência: [03-rf19-reagendamento-erro-duplicado.png](03-rf19-reagendamento-erro-duplicado.png)

### 4. 04-rf19-aprovacao-sucesso

- Perfil: COORDENADOR.
- Endpoint: `POST /estudos/3/solicitacoes-reagendamento/1/aprovacao`.
- Resultado esperado: HTTP 200.
- Resultado obtido: HTTP 200; verificações automatizadas aprovadas.

Corpo enviado:

```json
{
  "dataHoraAprovada": "2027-01-04T12:00:00+00:00"
}
```

Resposta observada:

```json
{
  "id": 1,
  "visitaAgendadaId": 2,
  "visitaPrevistaId": 2,
  "visitaNome": "Acompanhamento",
  "participacaoId": 1,
  "participanteId": 4,
  "participanteNome": "Participante Demo",
  "dataHoraOriginal": "2027-01-03T12:00:00Z",
  "dataHoraDesejada": "2027-01-04T12:00:00Z",
  "motivo": "Conflito de agenda fictício",
  "situacao": "APROVADA",
  "solicitadaEm": "2026-12-04T22:08:29.042849Z",
  "respondidaPorId": 3,
  "encerradaEm": "2026-12-04T22:08:40.596309Z",
  "dataHoraAprovada": "2027-01-04T12:00:00Z",
  "justificativaRecusa": null
}
```

Evidência: [04-rf19-aprovacao-sucesso.png](04-rf19-aprovacao-sucesso.png)

### 5. 05-rf19-segundo-pedido-sucesso

- Perfil: PARTICIPANTE.
- Endpoint: `POST /participante/visitas/3/reagendamentos`.
- Resultado esperado: HTTP 201.
- Resultado obtido: HTTP 201; verificações automatizadas aprovadas.

Corpo enviado:

```json
{
  "dataHoraDesejada": "2027-02-03T12:00:00+00:00",
  "motivo": "Agenda fictícia"
}
```

Resposta observada:

```json
{
  "id": 2,
  "situacao": "PENDENTE",
  "dataHoraOriginal": "2027-02-02T12:00:00Z",
  "dataHoraDesejada": "2027-02-03T12:00:00Z",
  "motivo": "Agenda fictícia",
  "solicitadaEm": "2026-12-04T22:08:45.702279Z",
  "dataHoraAprovada": null,
  "justificativaRecusa": null,
  "encerradaEm": null
}
```

Evidência: [05-rf19-segundo-pedido-sucesso.png](05-rf19-segundo-pedido-sucesso.png)

### 6. 06-rf19-recusa-sucesso

- Perfil: COORDENADOR.
- Endpoint: `POST /estudos/3/solicitacoes-reagendamento/2/recusa`.
- Resultado esperado: HTTP 200.
- Resultado obtido: HTTP 200; verificações automatizadas aprovadas.

Corpo enviado:

```json
{
  "justificativaRecusa": "Sem disponibilidade no horário"
}
```

Resposta observada:

```json
{
  "id": 2,
  "visitaAgendadaId": 3,
  "visitaPrevistaId": 3,
  "visitaNome": "Avaliação final",
  "participacaoId": 1,
  "participanteId": 4,
  "participanteNome": "Participante Demo",
  "dataHoraOriginal": "2027-02-02T12:00:00Z",
  "dataHoraDesejada": "2027-02-03T12:00:00Z",
  "motivo": "Agenda fictícia",
  "situacao": "RECUSADA",
  "solicitadaEm": "2026-12-04T22:08:45.702279Z",
  "respondidaPorId": 3,
  "encerradaEm": "2026-12-04T22:08:51.433495300Z",
  "dataHoraAprovada": null,
  "justificativaRecusa": "Sem disponibilidade no horário"
}
```

Evidência: [06-rf19-recusa-sucesso.png](06-rf19-recusa-sucesso.png)

## 5. Testes automatizados

Classes:

- `VisitaParticipanteServiceTest`
- `VisitaParticipanteControllerTest`
- `SolicitacaoReagendamentoServiceTest`
- `SolicitacaoReagendamentoControllerTest`
- `SolicitacaoReagendamentoTest`
- `AcompanhamentoPersistenciaIT`
- `ParticipantePedidosConcorrenciaIT`
- `ParticipantePedidosPersistenciaIT`
- `SolicitacaoReagendamentoConcorrenciaIT`
- `SolicitacaoReagendamentoPersistenciaIT`

Comando de execução (Windows):

```cmd
mvnw.cmd -B "-Dtest=VisitaParticipanteServiceTest,VisitaParticipanteControllerTest,SolicitacaoReagendamentoServiceTest,SolicitacaoReagendamentoControllerTest,SolicitacaoReagendamentoTest,AcompanhamentoPersistenciaIT,ParticipantePedidosConcorrenciaIT,ParticipantePedidosPersistenciaIT,SolicitacaoReagendamentoConcorrenciaIT,SolicitacaoReagendamentoPersistenciaIT" test -Dstyle.color=always
```

| Classe | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| VisitaParticipanteServiceTest | 37 | 0 | 0 | 0 |
| VisitaParticipanteControllerTest | 17 | 0 | 0 | 0 |
| SolicitacaoReagendamentoServiceTest | 42 | 0 | 0 | 0 |
| SolicitacaoReagendamentoControllerTest | 35 | 0 | 0 | 0 |
| SolicitacaoReagendamentoTest | 9 | 0 | 0 | 0 |
| AcompanhamentoPersistenciaIT | 28 | 0 | 0 | 0 |
| ParticipantePedidosConcorrenciaIT | 5 | 0 | 0 | 0 |
| ParticipantePedidosPersistenciaIT | 13 | 0 | 0 | 0 |
| SolicitacaoReagendamentoConcorrenciaIT | 4 | 0 | 0 | 0 |
| SolicitacaoReagendamentoPersistenciaIT | 12 | 0 | 0 | 0 |
| **Total** | 202 | 0 | 0 | 0 |

Resultado: 202 testes executados; 0 falhas, 0 erros e 0 ignorados.

Evidência: [execução Spring](../../spring/rf19-testes-spring.png).

## 6. Observações

Os cenários compartilham o estudo fictício em sequência. O print Spring é uma captura nativa do CMD ao final da execução Maven. O token CSRF é ocultado nos prints Swagger.
