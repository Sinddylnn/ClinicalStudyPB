# Roteiro de testes backend Release 2

Este roteiro descreve a execução dos testes do backend da Release 2 e a organização das evidências. Os resultados Spring e Swagger estão na [tabela de testes](../tabela-de-testes.md); o [relatório do Postman](postman/relatorio-execucao.md) registra somente execuções dessa ferramenta.

O backend tem uma suíte automatizada, organizada em testes padrão (`*Test`) e testes de integração (`*IT`). Não são duas suítes independentes nem duas categorias definidas apenas pelo nível de escopo: há testes unitários de serviços e testes de API com Spring/MockMvc entre os `*Test`; os `*IT` exercitam a integração com PostgreSQL real, incluindo persistência, migrações e constraints.

## 1. Regra por requisito

Para cada requisito com teste executado, registre:

- a captura da execução dos testes Spring;
- as capturas e o roteiro Swagger dos cenários executados;
- as capturas do Runner e o relatório Postman, quando a coleção cobrir o requisito.

## 2. Requisitos, responsáveis e cenários

| Requisito                                     | Responsável (Spring e Swagger) | Evidência de sucesso                                             | Evidência de erro                                                       |
| --------------------------------------------- | ------------------------------ | ---------------------------------------------------------------- | ----------------------------------------------------------------------- |
| RF12: agendamento e reagendamento             | Luiz                           | Agendamento e reagendamento                                      | Agendamento duplicado ou data inválida                                  |
| RF13: registrar e corrigir visitas            | Luiz                           | Registrar realizada, ausente e cancelada                         | Repetir registro de visita finalizada ou corrigir para a mesma situação |
| RF14: resultados fictícios das atividades     | Luiz                           | Registrar, editar e consultar resultados                         | Tentar cadastrar resultado duplicado                                    |
| RF15: histórico completo de visitas           | Luiz                           | Consultar histórico completo                                     | Acesso negado a participante (403)                                      |
| RF16: retirada do participante                | Georis                         | Retirar participante e cancelar visitas pendentes                | Tentar retirar novamente a participação                                 |
| RF17: consultar estudos do participante       | Georis                         | Participante consultar seus estudos                              | Consultar sem sessão autenticada                                        |
| RF18: próximas visitas e histórico            | Georis                         | Consultar próximas visitas e histórico (resposta vazia no print) | Consultar estudo sem vínculo com o participante                         |
| RF19: confirmação de presença e reagendamento | Luiz                           | Confirmar presença, solicitar, aprovar e recusar reagendamento   | Solicitação duplicada (409)                                             |
| RF20: retirada voluntária                     | Luiz                           | Solicitar e concluir retirada                                    | Solicitação duplicada (409) ou conclusão repetida (400)                 |
| RF21: painel de indicadores                   | Luiz                           | Coordenador consultar indicadores                                | Participante sem permissão (403)                                        |
| RF22: relatório PDF                           | Luiz                           | Pesquisador baixar relatório PDF                                 | Consulta sem autenticação (401)                                         |
| RF07: encerramento com solicitação pendente   | Georis                         | Encerrar o estudo depois de concluir o pedido                    | Encerrar com pedido pendente (400)                                      |

Os testes do Postman são de responsabilidade da Gabriela.

## 3. Estrutura das evidências

```text
releases/release2/evidencias/backend/
├── spring/
│   ├── rf07-testes-spring.png
│   ├── rf12-testes-spring.png ... rf22-testes-spring.png
│   ├── testes-spring-verify-release2.png
│   ├── testes-spring-integracao-release2.png
│   └── testes-spring-suite-completa-release2.png
├── swagger/
│   └── rf07, rf12/ ... rf22/ (prints 01-rfXX-descricao.png e roteiro.md)
├── jacoco/
│   ├── cobertura-jacoco-sprint03.png
│   ├── resumo-cobertura-terminal-sprint03.png
│   ├── cobertura-jacoco-sprint04.png
│   ├── resumo-cobertura-terminal-sprint04.png
│   ├── cobertura-jacoco-release2.png
│   └── resumo-cobertura-terminal-release2.png
└── postman/
    ├── rf12/ ... rf18/     (prints 01-rfXX-descricao.png)
    ├── rf19/, rf20/, rf21/ e rf22/       (pedidos do participante, painel e relatório, prints 01-rfXX-descricao.png)
    ├── runner/             (prints da execução completa)
    └── relatorio-execucao.md     
```

## 4. Preparar o ambiente

Na raiz do repositório:

```text
docker compose up -d db
docker compose ps
```

O PostgreSQL precisa aparecer como `healthy`. Em outro terminal, na pasta `backend`, defina `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` e execute `./mvnw spring-boot:run` (no PowerShell, `.\mvnw.cmd spring-boot:run`). Aguarde a mensagem de inicialização. Swagger em `http://localhost:8080/swagger-ui.html`.

**Dados de teste:** os roteiros RF12 a RF15 usam um estudo, uma participação e visitas preparados anteriormente por SQL. O script de preparação não foi encontrado entre as evidências da Release 2. Para reproduzir os exemplos, preparar registros equivalentes e atualizar os IDs conforme o banco utilizado.

## 5. Testes Spring (por requisito)

No PowerShell, coloque o argumento `-Dtest` entre aspas. A captura deve mostrar as classes, os testes terminados, a ausência de falhas e `BUILD SUCCESS`. Os arquivos desta release estão em `releases/release2/evidencias/backend/spring/`.

| Requisito   | Classes de teste                                                                                                                                                                                                                                                                                                                                                                   | Arquivo do print                                   |
| ----------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------- |
| RF07        | `EstudoControllerTest`, `EstudoEstadoTest`, `ParticipantePedidosPersistenciaIT`, `ParticipantePedidosConcorrenciaIT`, `DocumentacaoApiTest`                                                                                                                                                                                                                                         | `rf07-testes-spring.png`                           |
| RF12 e RF13 | `VisitaAgendadaControllerTest`, `VisitaAgendadaServiceTest`                                                                                                                                                                                                                                                                                                                        | `rf12-testes-spring.png`, `rf13-testes-spring.png` |
| RF14        | `ResultadoAtividadeControllerTest`, `ResultadoAtividadeServiceTest`                                                                                                                                                                                                                                                                                                                | `rf14-testes-spring.png`                           |
| RF15        | `HistoricoParticipacaoControllerTest`, `HistoricoParticipacaoServiceTest`                                                                                                                                                                                                                                                                                                          | `rf15-testes-spring.png`                           |
| RF16        | `RetiradaParticipanteControllerTest`, `RetiradaParticipanteServiceTest`                                                                                                                                                                                                                                                                                                            | `rf16-testes-spring.png`                           |
| RF17 e RF18 | `ParticipanteConsultaControllerTest`, `ParticipanteConsultaServiceTest`                                                                                                                                                                                                                                                                                                            | `rf17-testes-spring.png`, `rf18-testes-spring.png` |
| RF19        | `VisitaParticipanteServiceTest`, `VisitaParticipanteControllerTest`, `SolicitacaoReagendamentoServiceTest`, `SolicitacaoReagendamentoControllerTest`, `SolicitacaoReagendamentoTest`, `AcompanhamentoPersistenciaIT`, `ParticipantePedidosConcorrenciaIT`, `ParticipantePedidosPersistenciaIT`, `SolicitacaoReagendamentoConcorrenciaIT`, `SolicitacaoReagendamentoPersistenciaIT` | `rf19-testes-spring.png`                           |
| RF20        | `SolicitacaoRetiradaServiceTest`, `SolicitacaoRetiradaParticipanteControllerTest`, `SolicitacaoRetiradaControllerTest`, `RetiradaParticipanteServiceTest`, `RetiradaParticipanteControllerTest`, `SolicitacaoRetiradaTest`, `ParticipantePedidosPersistenciaIT`, `ParticipantePedidosConcorrenciaIT`, `AcompanhamentoPersistenciaIT`                                               | `rf20-testes-spring.png`                           |
| RF21        | `IndicadoresPainelServiceTest`, `IndicadoresPainelControllerTest`, `IndicadoresPainelIT`                                                                                                                                                                                                                                                                                           | `rf21-testes-spring.png`                           |
| RF22        | `RelatorioEstudoServiceTest`, `RelatorioEstudoControllerTest`, `IndicadoresPainelIT`                                                                                                                                                                                                                                                                                               | `rf22-testes-spring.png`                           |

O Maven Surefire seleciona por padrão classes `*Test`, por isso `./mvnw verify` executa os testes padrão, mas não seleciona as classes `*IT`. O projeto não configura o Failsafe para descobrir e executar `*IT` automaticamente. O CI separa as execuções para controlar o banco PostgreSQL: roda `./mvnw -B test "-Dtest=*IT"` com o banco de testes e depois `./mvnw -B verify` para o build, os testes padrão e as verificações JaCoCo.

Para executar as duas categorias em uma chamada e incluir os testes de integração na verificação de cobertura, use o seletor explícito para ambas e a fase `verify`. Os `*IT` exigem as variáveis `CLINICALSTUDYPB_TEST_DB_*` apontando para o PostgreSQL descartável. Limitar o pool Hikari a quatro conexões por contexto evita exceder o limite de conexões do PostgreSQL durante a criação de vários contextos Spring. Na etapa de testes de persistência, o CI define `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=4` e `SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE=1`:

```bash
./mvnw -B clean '-Dtest=*Test,*IT' -Dspring.datasource.hikari.maximum-pool-size=4 verify
```

`test` executa os testes, mas não alcança as metas `verify` onde o JaCoCo gera o relatório e verifica a cobertura. Portanto, o comando combinado com `test` é útil para confirmar a contagem, mas use `verify` para a validação completa e cobertura.

### Regressão completa da Release 2

| Execução                                             | Resultado                                                     | Evidência                                                             |
| ---------------------------------------------------- | -------------------------------------------------------------:| --------------------------------------------------------------------- |
| Testes padrão, `./mvnw -B clean verify`              | 950 testes, 0 falhas, 0 erros, 0 ignorados; `BUILD SUCCESS`   | [Execução verify](spring/testes-spring-verify-release2.png)           |
| Integração PostgreSQL, `./mvnw -B test "-Dtest=*IT"` | 123 testes, 0 falhas, 0 erros, 0 ignorados; `BUILD SUCCESS`   | [Execução *IT](spring/testes-spring-integracao-release2.png)          |
| Seleção conjunta, `./mvnw test "-Dtest=*Test,*IT"`   | 1.073 testes, 0 falhas, 0 erros, 0 ignorados; `BUILD SUCCESS` | [Execução conjunta](spring/testes-spring-suite-completa-release2.png) |

As contagens confirmam que 950 testes padrão mais 123 de integração resultam nos 1.073 testes da seleção conjunta. A captura conjunta usa a fase `test`; a execução completa com `verify` e pool limitado também foi validada, gerando a cobertura indicada na seção 8. As imagens dos resultados antigos da Sprint 4 foram substituídas pelas evidências atuais da Release 2.

## 6. Swagger

Nos prints, registre a requisição executada e sua resposta, com endpoint, status HTTP e JSON; a seção "Example Value" sozinha não comprova o teste. Quando necessário, autentique-se como coordenador ou participante pelo fluxo de CSRF e login descrito na documentação. Os dados são fictícios. Cada cenário registrado na tabela aponta para sua captura e para o roteiro correspondente em `swagger/rfXX/`.

Os roteiros Swagger estão em `swagger/rf07/roteiro.md`, `swagger/rf12/roteiro.md` a `swagger/rf22/roteiro.md`. 24 cenários da Sprint 3 e 17 da Sprint 4, totalizando **41 cenários cadastrados com capturas**.

| Requisito | Cenários da Sprint 4 | Roteiro                                                          |
| --------- | --------------------:| ---------------------------------------------------------------- |
| RF07      | 2                    | [Encerramento com solicitação pendente](swagger/rf07/roteiro.md) |
| RF17      | 1                    | [Estudo retirado com data da retirada](swagger/rf17/roteiro.md)  |
| RF19      | 6                    | [Confirmação e reagendamento](swagger/rf19/roteiro.md)           |
| RF20      | 4                    | [Retirada voluntária](swagger/rf20/roteiro.md)                   |
| RF21      | 2                    | [Painel de indicadores](swagger/rf21/roteiro.md)                 |
| RF22      | 2                    | [Relatório PDF](swagger/rf22/roteiro.md)                         |

As capturas mostram as respostas reais, com tokens ocultados. O PDF da RF22 tem sua disponibilização comprovada no Swagger; conteúdo e privacidade são verificados nos testes Spring.

## 7. Postman

A coleção `docs/postman/ClinicalStudyPB.postman_collection.json` reúne as pastas **1 a 7 e 14** (Release 1) e as pastas **8 a 13** (**RF12 a RF22** e sessão do app), com 270 requisições e 499 testes.

| Item                 | Como fazer                                                                                                                                                                                                                                                                |
| -------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Coleção              | Manter atualizadas em `docs/postman/ClinicalStudyPB.postman_collection.json` as pastas da Release 2 (pastas **8 a 13**, cobrindo agendamento, situação/correção, resultados, histórico, retirada, consultas do participante, pedidos do participante, painel e relatório) |
| Execução             | Importar a coleção e o ambiente `Local` (`docs/postman/Local.postman_environment.json`); cada pasta faz o login do perfil de que precisa e a coleção não depende de IDs fixos.                                                                                            |
| Prints por requisito | Runner mostrando a pasta do requisito, em `postman/rfXX/`, com o nome `01-rfXX-descricao.png`                                                                                                                                                                             |
| Execução completa    | Print do Runner com a execução em `postman/runner/`                                                                                                                                                                                                                       |
| Relatório            | `postman/relatorio-execucao.md`, tomando como referência o formato da Release 1 ([relatório da Release 1](../../../release1/evidencias/backend/postman/relatorio-execucao.md)) e registrando as condições reais de execução da Release 2                                  |

Rotas cobertas:

| Requisito   | Rotas                                                                                                                                                     |
| ----------- | --------------------------------------------------------------------------------------------------------------------------------------------------------- |
| RF12        | `POST /estudos/{estudoId}/participacoes/{participacaoId}/visitas` e `PUT /estudos/{estudoId}/participacoes/{participacaoId}/visitas/{visitaAgendadaId}`   |
| RF13        | `PATCH .../visitas/{visitaAgendadaId}/situacao` e `POST .../visitas/{visitaAgendadaId}/correcoes`                                                         |
| RF14        | `GET` e `POST .../visitas/{visitaAgendadaId}/resultados`; `PUT .../visitas/{visitaAgendadaId}/resultados/{resultadoId}`                                   |
| RF15        | `GET /estudos/{estudoId}/participacoes/{participacaoId}/historico`                                                                                        |
| RF16        | `POST /estudos/{estudoId}/participacoes/{participacaoId}/retirada`                                                                                        |
| RF17 e RF18 | `GET /participante/estudos`, `/participante/visitas/proximas` e `/participante/visitas/historico`                                                         |
| RF19        | `POST /participante/visitas/{visitaId}/confirmacao` e `/reagendamentos`; `GET` e `POST .../solicitacoes-reagendamento` (listar, `/aprovacao` e `/recusa`) |
| RF20        | `POST /participante/estudos/{estudoId}/retirada-solicitacoes`; `GET` e `POST .../solicitacoes-retirada` (listar e `/conclusao`)                           |
| RF21        | `GET /estudos/{estudoId}/indicadores`                                                                                                                     |
| RF22        | `GET /estudos/{estudoId}/relatorio`                                                                                                                       |

## 8. Cobertura (JaCoCo)

### Sprint 3: histórico

A execução completa da suíte do backend (`./mvnw -B verify` após `./mvnw -B test "-Dtest=*IT"`) totalizou **586 testes executados sem falhas** (`0` erros, `0` falhas).

- **Cobertura total de linhas:** **97,7%** (`1891` de `1936` linhas cobertas).
- **Cobertura dos pacotes de negócio (`.service`, meta mínima de 80%):** **98,1%** (`1010` de `1030` linhas cobertas) - com `estudos.service` em **97%** de instruções, `recrutamento.service` em **95%** e `usuarios.service` em **97%**.

Evidências históricas da Sprint 3: [relatório JaCoCo](jacoco/cobertura-jacoco-sprint03.png) e [resumo do terminal](jacoco/resumo-cobertura-terminal-sprint03.png).

### Release 2: regressão completa

A execução conjunta mais recente totalizou **1.073 testes**, sendo 950 testes padrão e 123 de integração, sem falhas, erros ou testes ignorados. O JaCoCo foi gerado com ambas as categorias selecionadas e os limites configurados foram atendidos.

| Métrica                       | Cobertura |
| ----------------------------- | ---------:|
| Instruções                    | 98,12%    |
| Branches                      | 90,54%    |
| Linhas                        | 98,58%    |
| Métodos                       | 98,07%    |
| Classes                       | 100,00%   |
| Linhas dos pacotes de serviço | 98,42%    |

Os limites configurados no JaCoCo foram atendidos. A cobertura indica código executado, não ausência de defeitos. As medições das Sprints 3 e 4 correspondem a versões distintas do projeto.

Evidências da regressão completa da Release 2: [relatório JaCoCo](jacoco/cobertura-jacoco-release2.png) e [resumo do terminal](jacoco/resumo-cobertura-terminal-release2.png). A medição anterior da Sprint 4, com 1.001 testes, permanece como histórico e não representa os percentuais atuais: [relatório JaCoCo](jacoco/cobertura-jacoco-sprint04.png) e [resumo do terminal](jacoco/resumo-cobertura-terminal-sprint04.png).
