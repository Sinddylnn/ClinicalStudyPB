# Execução Postman da Release 2

A coleção [`docs/postman/ClinicalStudyPB.postman_collection.json`](../../../../../docs/postman/ClinicalStudyPB.postman_collection.json) cobre a API das Releases 1 e 2. Ela tem **270 requisições** e **499 testes automatizados**, organizados em 14 pastas, e roda inteira no Collection Runner, na ordem, com o ambiente `Local` ([passo a passo](../../../../../docs/postman/execucao.md)).

## Resultado

| Item | Valor |
|---|---|
| Data da execução | 09/12/2026 |
| Ambiente | `Local` (backend em `http://localhost:8080`, PostgreSQL 17.11 via Docker Compose) |
| Iterações / atraso | 1 / 0 ms |
| Requisições | 270 |
| Testes | 499 |
| Aprovados | 499 |
| Falhas | 0 |
| Erros | 0 |
| Duração | 2 min 36 s |
| Evidência | [Execução completa](runner/Release2_Postman_Execucao_Completa_499_testes_0_falhas.png) |

A execução base da Release 1, com 102 testes, continua registrada em [00-runner-base-release1.png](runner/00-runner-base-release1.png).

## Pastas da coleção

| Pasta | Conteúdo | Release / requisitos |
|---|---|---|
| 1 a 7 | Autenticação, usuários, troca de sessão, estudos, estados, protocolo, candidatos, elegibilidade, consentimento e inclusão | Release 1 (RF01 a RF11) |
| 8 | Agendamento, reagendamento e consulta de visita (Coordenador) | RF12 |
| 9 | Participante e sessão do aplicativo móvel: login, logout, estudos, próximas visitas, histórico e acessos negados | RF17, RF18 e sessão do app |
| 10 | Registro de visitas, correções e resultados (Coordenador), com conferência do painel com visita ausente | RF13, RF14 e RF21 |
| 11 | Pedidos do participante: confirmação de presença, pedidos de reagendamento e de retirada, aprovação e recusa pelo coordenador, acessos negados e outro participante, com conferência do painel com visita pendente | RF19, RF20 e RF21 |
| 12 | Histórico, retirada e acesso por perfil, com a conferência do painel depois da retirada e a conferência dos pedidos encerrados pela retirada | RF15, RF16, RF19, RF20 e RF21 |
| 13 | Painel de indicadores e relatório PDF: contagens, perfis, erros 400, 401 e 404 e acesso negado | RF21 e RF22 |
| 14 | Encerrar sessão e rota protegida sem sessão | RF02 |

## Observações de execução

- **Sem identificadores fixos:** estudo, participação e visitas são criados e guardados em variáveis durante a própria execução. A coleção não depende de dados prévios no banco e pode ser executada mais de uma vez.
- **Datas calculadas:** a API só agenda visitas de hoje em diante e dentro do período do estudo, e só registra como realizada ou ausente uma visita de hoje ou anterior. Por isso o estudo da pasta 6 começa na data da execução (fuso America/Recife) e as visitas usam a hora atual.
- **Perfis e sessões:** cada pasta faz o login do perfil de que precisa (Pesquisador, Coordenador ou Participante) e encerra a sessão antes de trocar de perfil.
- **Respostas verificadas:** além do status HTTP, os testes conferem o código de erro (por exemplo `VISITA_JA_AGENDADA`, `DATA_VISITA_INVALIDA`, `CORRECAO_BLOQUEADA`, `RESULTADO_JA_REGISTRADO`, `PARTICIPACAO_JA_RETIRADA`, `SOLICITACAO_JA_PENDENTE`, `SOLICITACAO_NAO_PENDENTE`) e o conteúdo das respostas do participante, que não traz dados de quem respondeu ao pedido nem motivo ou justificativa na própria visita.
- **Pedidos:** a visita do participante é reagendada para o futuro antes dos pedidos. A mesma visita recebe três pedidos de reagendamento em sequência: um recusado, um aprovado (a data da visita muda e a confirmação de presença é limpa) e um que fica pendente até a retirada, que o cancela. O pedido de retirada é concluído pela retirada direta do coordenador. Um segundo participante e um coordenador sem vínculo com o estudo, criados pelo Administrador durante a execução, comprovam o 404 para dados de outra pessoa.
- **Painel:** as seis contagens são conferidas com valores exatos em três momentos: com uma visita ausente (que não conta como realizada nem como pendente), com visita pendente e depois da retirada (total histórico preservado). Para os casos sem vínculo com o estudo, o Administrador cria, durante a execução, um pesquisador e um coordenador que não pertencem a ele.
- **Relatório:** os testes conferem o tipo `application/pdf`, o anexo com o nome completo `relatorio-estudo-{id}.pdf` (com o id do estudo consultado), o cabeçalho `no-store`, o `Content-Length` presente e maior que zero e o início `%PDF-` do arquivo.
- **Primeiro acesso:** o backend exige a troca de senha no primeiro login das contas criadas pelo administrador. A coleção faz a troca por script (senha temporária e volta à original) quando o login responde `deveTrocarSenha: true`, sem mudar o total de requisições nem de testes. Cada troca adiciona menos de 1 segundo. Se ela falhar, um teste chamado "Primeiro acesso: troca de senha concluída" reprova no Runner e a variável `falhaPrimeiroAcesso` guarda o motivo.
- **Datas da participação:** a consulta de estudos do participante confere `dataInclusao` e `dataRetirada` (nula enquanto a participação está ATIVA e preenchida, igual ou posterior à inclusão, depois da retirada).

## Limitações conhecidas

- A expiração real da sessão por tempo não é simulada pelo Runner. O cenário é coberto pela rota protegida sem sessão, que devolve 401.
- Cenários de acesso negado para o perfil Administrador nas rotas de histórico e retirada ainda não foram incluídos. Nos pedidos, no painel e no relatório eles já existem.
- A conclusão de um pedido de retirada pelo endpoint próprio (`POST .../conclusao`) não tem cenário de sucesso, porque a coleção tem um único participante incluído e a retirada direta já usa a participação. O pedido é verificado como CONCLUIDA pela retirada direta e pelo 400 ao tentar concluí-lo de novo.
- O conteúdo do PDF não é lido pelo Postman: são verificados o status, os cabeçalhos e o início do arquivo. O texto do relatório é testado nos testes automatizados do backend.

## Onde ver os resultados

Os resultados por cenário estão na [tabela de testes da Release 2](../../tabela-de-testes.md), e os prints de cada requisito estão nas pastas `rf12` a `rf22` desta pasta.