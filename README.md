# ClinicalStudyPB

![capa.png](assets/capa.png)

>Projeto acadêmico desenvolvido na disciplina de Engenharia de Software II da UEPB, no período 2026.2.

O ClinicalStudyPB é um sistema de gestão de estudos clínicos com dados fictícios. A proposta reúne uma aplicação web para a equipe responsável pelos estudos, um aplicativo para os participantes e uma API compartilhada entre essas interfaces.

## Sobre o sistema

O sistema permite gerenciar usuários, cadastrar estudos, organizar o recrutamento e acompanhar participantes e visitas. A aplicação web concentra as atividades administrativas e de pesquisa, enquanto o aplicativo permite ao participante consultar informações sobre sua participação e realizar as ações previstas para seu perfil.

| Perfil | Responsabilidade |
|---|---|
| Administrador | Gerencia as contas de usuário. |
| Pesquisador | Cadastra estudos, configura protocolos, acompanha os seus estudos pelo painel e consulta o histórico dos participantes. |
| Coordenador | Atua nos estudos aos quais está vinculado: conduz o recrutamento, agenda e registra visitas, responde aos pedidos dos participantes e acompanha o painel. |
| Participante | Representa a pessoa incluída no estudo. Pelo aplicativo, consulta os seus estudos e visitas, confirma presença e pede reagendamento ou retirada. |

O desenvolvimento está organizado em três releases e seis sprints. As funcionalidades são entregues gradualmente, seguindo os requisitos da disciplina e o planejamento registrado no Azure DevOps.

Como se trata de um projeto acadêmico, são utilizados dados fictícios. O sistema não realiza diagnósticos nem decisões clínicas automatizadas.

### Equipe

A equipe é formada por seis integrantes. Optamos 
por manter fixos os papéis disponíveis até o final do projeto, a única alternância é do PO que varia a cada Sprint, conforme definido pela professora.

| Integrante | Papel | 
|------------|-------|
| Georis Samuel | Tech Leader / Gerente | 
| Luiz Inácio| Desenvolvedor Backend |
| Suelle Maciel | Desenvolvedora Web (Web 1) |
| Sinddy Nóbrega | Desenvolvedora Web (Web 2) |
| Horlan Lacerda | Desenvolvedor Mobile |
| Gabriela Andrade | QA / DevOps | 

---

## Arquitetura


<div align="center">
  <img src="assets/fluxo_geral.png" alt="visão geral proposta" width="70%">
</div>

A aplicação web e o aplicativo se comunicam com o mesmo backend por meio de uma API REST. O backend concentra as regras de negócio, o controle de acesso e a comunicação com o banco de dados.


<p align="center">
  <img src="docs/diagramas/01_visao_geral.png" alt="Visão geral do sistema" width="60%">
</p>

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/diagramas/06_componentes_uml.png" alt="Componentes" width="100%"><br>
      <sub>Componentes</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/diagramas/07_camadas_backend.png" alt="Camadas do backend" width="100%"><br>
      <sub>Camadas do backend</sub>
    </td>
  </tr>
</table>

<br>

As interfaces não acessam diretamente o banco. Dessa forma, as regras e os dados permanecem centralizados, mesmo quando são utilizados em telas diferentes.


### Casos de uso

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/diagramas/02_casos_acesso_estudos.png" alt="Casos de uso: acesso e estudos" width="100%"><br>
      <sub>Acesso e estudos</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/diagramas/03_casos_recrutamento.png" alt="Casos de uso: recrutamento" width="100%"><br>
      <sub>Recrutamento</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/diagramas/04_casos_acompanhamento.png" alt="Casos de uso: acompanhamento" width="100%"><br>
      <sub>Acompanhamento</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/diagramas/05_casos_participante.png" alt="Casos de uso: participante" width="100%"><br>
      <sub>Participante</sub>
    </td>
  </tr>
</table>

<br>

### Modelos de domínio
Os modelos estão separados para tornar legíveis dois conjuntos relacionados do domínio, sem representar dois sistemas independentes
<p align="center">
  <img src="docs/diagramas/09_modelo_dominio_estudos.png" alt="Modelo de domínio: estudos e protocolos" width="60%">
</p>

<p align="center">
  <img src="docs/diagramas/11_modelo_dominio_recrutamento.png" alt="Modelo de domínio: recrutamento e inclusão" width="60%"><br>
</p>

<p align="center">
  <img src="docs/diagramas/15_modelo_dominio_acompanhamento.png" alt="Modelo de domínio: acompanhamento do participante" width="60%"><br>
</p>

<br>

### Sequência do fluxo principal

<p align="center">
  <img src="docs/diagramas/08_sequencia_cadastro.png" alt="Sequência do cadastro" width="70%">
</p>

Os fluxos da Release 2 têm diagramas de sequência próprios, das telas até o banco: [visitas](docs/diagramas/13_sequencia_visitas.png), [resultados e retirada](docs/diagramas/14_sequencia_resultados_retirada.png), [pedidos do participante](docs/diagramas/16_sequencia_pedidos_participante.png) e [painel e relatório](docs/diagramas/17_sequencia_painel_relatorio.png).

<br>

---

## Funcionalidades desenvolvidas

### Release 1

A tabela resume os requisitos da Release 1. As capturas e descrições detalhadas estão organizadas na pasta de evidências e no [README da Release 1](releases/release1/README.md).

| RF | Comportamento | Situação na Release 1 | Evidências web |
|---|---|---|---|
| RF01 | Cadastrar, listar, editar, desativar e reativar usuários, com validação de e-mail e proteção do último administrador ativo. | Concluído | [Usuário cadastrado](releases/release1/evidencias/web/04-usuario-cadastrado.png), [e-mail duplicado](releases/release1/evidencias/web/12-email-duplicado.png), [bloqueio do último administrador](releases/release1/evidencias/web/13-ultimo-administrador.png). |
| RF02 | Autenticar usuários e encerrar a sessão. | Concluído | [Login realizado](releases/release1/evidencias/web/01-login-sucesso-admin.png), [credenciais inválidas](releases/release1/evidencias/web/10-credenciais-invalidas.png), [sessão encerrada](releases/release1/evidencias/web/09-logout-sessao-encerrada.png), [sessão expirada](releases/release1/evidencias/web/15-sessao-expirada.png). |
| RF03 | Restringir funcionalidades conforme o perfil e o vínculo com o estudo. | Concluído | [Início do pesquisador](releases/release1/evidencias/web/02-inicio-pesquisador.png), [acesso negado](releases/release1/evidencias/web/14-acesso-negado.png). |
| RF04 | Cadastrar e listar estudos, com validações e persistência. | Concluído | [Lista de estudos](releases/release1/evidencias/web/44-estudos-lista.png), [estudo cadastrado](releases/release1/evidencias/web/45-estudo-cadastrado.png), [datas inválidas](releases/release1/evidencias/web/46-estudo-datas-invalidas.png). |
| RF05 | Definir critérios de inclusão e exclusão. | Concluído | [Critérios cadastrados](releases/release1/evidencias/web/19-rf05-criterios-sucesso.png), [erro de validação](releases/release1/evidencias/web/20-rf05-criterios-erro.png). |
| RF06 | Definir visitas previstas e atividades. | Concluído | [Visitas e atividades](releases/release1/evidencias/web/21-rf06-visitas-sucesso.png), [erro de validação](releases/release1/evidencias/web/22-rf06-visitas-erro.png). |
| RF07 | Gerenciar os estados do estudo conforme as regras de transição. | Concluído | [Transição bloqueada por pendências](releases/release1/evidencias/web/23-rf07-estado-erro.png), [confirmação da transição](releases/release1/evidencias/web/24-rf07-estado-confirmacao.png), [recrutamento iniciado](releases/release1/evidencias/web/25-rf07-estado-sucesso.png). |
| RF08 | Cadastrar e listar candidatos vinculados ao estudo. | Concluído | [Lista de candidatos](releases/release1/evidencias/web/28-recrutamento-lista-candidatos.png), [candidato cadastrado](releases/release1/evidencias/web/29-candidato-cadastrado.png), [campos inválidos](releases/release1/evidencias/web/34-candidato-campos-invalidos.png), [e-mail repetido](releases/release1/evidencias/web/35-candidato-email-repetido.png), [estudo fora do recrutamento](releases/release1/evidencias/web/36-candidato-estudo-fora-recrutamento.png). |
| RF09 | Avaliar a elegibilidade dos candidatos com base nos critérios do estudo. | Concluído | [Elegibilidade confirmada](releases/release1/evidencias/web/30-elegibilidade-elegivel.png), [candidato inelegível](releases/release1/evidencias/web/38-elegibilidade-inelegivel.png), [avaliação sem resposta](releases/release1/evidencias/web/37-elegibilidade-sem-resposta.png). |
| RF10 | Registrar consentimento simulado, com aceite ou recusa. | Concluído | [Consentimento registrado](releases/release1/evidencias/web/31-consentimento-registrado.png), [sem resposta de avaliação](releases/release1/evidencias/web/39-consentimento-sem-resposta.png), [sem avaliação](releases/release1/evidencias/web/40-consentimento-sem-avaliacao.png). |
| RF11 | Incluir candidatos elegíveis, respeitando o consentimento e o limite de vagas. | Concluído | [Condições de inclusão atendidas](releases/release1/evidencias/web/32-inclusao-condicoes-atendidas.png), [participante incluído](releases/release1/evidencias/web/33-participante-incluido.png), [consentimento recusado](releases/release1/evidencias/web/41-inclusao-consentimento-recusado.png), [candidato inelegível](releases/release1/evidencias/web/42-inclusao-candidato-inelegivel.png), [e-mail da conta diferente](releases/release1/evidencias/web/43-inclusao-email-diferente.png). |


### Release 2

A Release 2 trouxe o acompanhamento dos participantes na web e levou o participante para o aplicativo, que passou a consumir a API com a conta do participante. A tabela resume os requisitos. As descrições completas, as evidências de backend e o processo das sprints estão no [README da Release 2](releases/release2/README.md).

| RF | Comportamento | Situação na Release 2 | Evidências |
|---|---|---|---|
| RF02 e RF03 (app) | Login, logout e acesso restrito ao participante no aplicativo. | Concluído | [Login no app](releases/release2/evidencias/mobile/03-rf02-login-sucesso.jpeg), [pesquisador bloqueado](releases/release2/evidencias/mobile/05-rf02-acesso-pesquisador-bloqueado.jpeg). |
| RF12 | Agendar e reagendar visitas a partir das visitas previstas do protocolo. | Concluído | [Visita agendada](releases/release2/evidencias/web/04-rf12-agendamento-sucesso.png), [visita já agendada](releases/release2/evidencias/web/05-rf12-agendamento-erro-duplicado.png). |
| RF13 | Registrar realização, ausência e cancelamento, com correção justificada. | Concluído | [Correção registrada](releases/release2/evidencias/web/12-rf13-correcao-sucesso.png), [cancelamento sem motivo](releases/release2/evidencias/web/08-rf13-cancelamento-erro-motivo.png). |
| RF14 | Registrar resultados fictícios das atividades de uma visita realizada. | Concluído | [Resultados salvos](releases/release2/evidencias/web/27-rf14-resultados-sucesso.png), [visita não realizada](releases/release2/evidencias/web/29-rf14-resultados-visita-nao-realizada.png). |
| RF15 | Consultar o histórico do participante em ordem cronológica. | Concluído | [Histórico](releases/release2/evidencias/web/30-rf15-historico-pesquisador.png), [participante não encontrado](releases/release2/evidencias/web/31-rf15-historico-nao-encontrado.png). |
| RF16 | Registrar a retirada do participante, com motivo obrigatório. | Concluído | [Retirada registrada](releases/release2/evidencias/web/22-rf16-retirada-sucesso.png), [motivo obrigatório](releases/release2/evidencias/web/20-rf16-retirada-erro-motivo-obrigatorio.png). |
| RF17 | Consultar os estudos do participante no app. | Concluído | [Participação ativa](releases/release2/evidencias/mobile/08-rf17-estudos-participacao-ativa.jpeg), [falha ao carregar](releases/release2/evidencias/mobile/20-rf17-estudos-erro-carregamento.jpeg). |
| RF18 | Consultar as próximas visitas e o histórico de comparecimento no app. | Concluído | [Visita agendada](releases/release2/evidencias/mobile/11-rf18-visitas-visita-agendada.jpeg), [histórico](releases/release2/evidencias/mobile/12-rf18-visitas-historico-visitas-canceladas.jpeg). |
| RF19 | Confirmar presença e pedir reagendamento pelo app, com resposta do coordenador na web. | Concluído | [Presença confirmada](releases/release2/evidencias/mobile/24-rf19-confirmar-presenca-confirmada-sucesso.jpeg), [pedidos na web](releases/release2/evidencias/web/37-rf19-rf20-pedidos-do-estudo.png), [recusa sem justificativa](releases/release2/evidencias/web/38-rf19-recusa-erro-justificativa.png). |
| RF20 | Pedir a retirada voluntária pelo app, concluída pelo coordenador na web. | Concluído | [Pedido pendente](releases/release2/evidencias/mobile/39-rf20-retirada-pedido-pendente-com-motivo-sucesso.jpeg), [retirada concluída na web](releases/release2/evidencias/web/44-rf20-conclusao-sucesso.png). |
| RF21 | Painel com seis indicadores por estudo. | Concluído | [Painel do pesquisador](releases/release2/evidencias/web/66-rf21-painel-pesquisador.png), [estudo não encontrado](releases/release2/evidencias/web/70-rf21-estudo-nao-encontrado.png), [administrador sem acesso](releases/release2/evidencias/web/71-rf21-rf22-administrador-acesso-negado.png). |
| RF22 | Relatório simplificado do estudo em PDF. | Concluído | [Relatório baixado](releases/release2/evidencias/web/68-rf22-relatorio-baixado.png), [PDF aberto](releases/release2/evidencias/web/69-rf22-relatorio-pdf.png). |

Na Sprint 4, o RF01, o RF02 e o RF11 ganharam a troca de senha, com troca obrigatória no primeiro acesso ([tela](releases/release2/evidencias/web/52-rf02-primeiro-acesso-troca-obrigatoria.png)), o aviso de nome divergente na inclusão ([aviso](releases/release2/evidencias/web/64-rf11-inclusao-aviso-nome-divergente.png)) e o bloqueio da troca de e-mail de participante com participação ([erro](releases/release2/evidencias/web/61-rf01-email-com-vinculos.png)).

A auditoria das operações (D12) ficou fora do escopo da Release 2, por acordo com a professora.

### Protótipo mobile da Release 1 (Expo)

Na Release 1, foi preparada uma versão navegável do aplicativo mobile com Expo. Vale ressaltar que as telas abaixo registram a estrutura inicial e servem de protótipo para as funcionalidades mobile previstas para as próximas sprints.
Nesta entrega, o aplicativo ainda não consome a API, por isso, as capturas demonstram a execução e a navegação entre telas.

| Tela ou evidência | Captura |
|---|---|
| Tela inicial no emulador Android | [Ver captura](releases/release1/evidencias/mobile/Release1_Mobile_Emulador_Pixel4a_Tela_Inicio.png) |
| Navegação do protótipo | [Ver captura](releases/release1/evidencias/mobile/02-navegacao.png) |
| Aba Estudos | [Ver captura](releases/release1/evidencias/mobile/Release1_Mobile_Emulador_Pixel4a_Aba_Estudos.png) |
| Aba Visitas | [Ver captura](releases/release1/evidencias/mobile/Release1_Mobile_Emulador_Pixel4a_Aba_Visitas.png) |
| Aba Perfil | [Ver captura](releases/release1/evidencias/mobile/Release1_Mobile_Emulador_Pixel4a_Aba_Perfil.png) |
| Tela inicial em dispositivo físico com Expo Go | [Ver captura](releases/release1/evidencias/mobile/Release1_Mobile_Celular_S24_Android16_Tela_Inicio.jpeg) |


---
## Stack tecnológico e pré-requisitos

| Componente | Tecnologia e versão |
|---|---|
| Backend | Java 21, Spring Boot 4.1.1, Maven Wrapper 3.9.16, PDFBox 3.0.8 (relatório em PDF) |
| Web | React 19.2.3, TypeScript 6.0.3, Vite 8.3.5, Node.js 24.22.0 |
| Testes web | Vitest 5.0.5, Testing Library e Playwright 1.65.1 (E2E) |
| Mobile | React Native 0.88.0, Expo 58.0.17, React 19.3.0, TypeScript 6.0.3, Node.js 24.11.1 |
| Testes mobile | Jest 30.5.2, Jest Expo 58.0.12, React Native Testing Library 14.1.0 e Maestro (E2E) |
| Banco de dados | PostgreSQL 17.11 e Flyway |
| Ambiente local | Docker e Docker Compose v2.20 ou superior |
| API | OpenAPI e Swagger UI |

**Pré-Requisitos**
- Para executar o backend fora do Docker, é necessário JDK 21 completo, incluindo `java` e `javac`.
- Para o mobile, é necessário Android Studio com emulador ou um dispositivo com Expo Go.

**Observações:**
- As versões de Node registradas para web e mobile são diferentes devido à compatibilidade entre as frameworks e android emulator.
- A arquitetura e o stack definidos no nosso documento de Kickoff estão configurados no repositório, porém, o estado funcional de cada componente varia por release: consulte a documentação da entrega para distinguir módulos implementados, interfaces prototipadas e integrações ainda pendentes

---

## Organização do repositório

```text
🔎 ClinicalStudyPB/
│
├── 📁 backend/               API Java + Spring Boot ⟶ Georis e Luiz
├── 📁 web/                   Interface React ⟶ Suelle e Sinddy
├── 📁 mobile/                Aplicativo React Native + Expo ⟶ Horlan
├── 📁 docs/                  Decisões, diagramas e guias técnicos (autenticação, OpenAPI, Docker, modelagem, Postman)
├── 📁 assets/                Arquivos avulsos úteis
│
└── 📁 releases/              Documentação e evidências de cada release
    │
    ├── 📁 release1/          
    │   ├── 📁 evidencias/    Capturas e relatórios (web, mobile, backend)
    │   └── 📁 sprints/       Planning, review e burndown de cada sprint
    │
    ├── 📁 release2/          
    │   ├── 📁 evidencias/    Capturas e relatórios (web, mobile, backend) e tabela de testes
    │   └── 📁 sprints/       Planning, review e burndown de cada sprint
    │
    └── 📁 release3/       
```

Gabriela apoia os testes integrados (Postman, Playwright e regressão em ambiente limpo) e prepara o ambiente com Docker Compose e a automação com GitHub Actions. Cada integrante também é responsável por testar e documentar o que implementa.


---

## Executar o projeto

### Executar banco, backend e web com Docker (caminho recomendado) 🐳

Na raiz do repositório, com o Docker em execução:

```bash
docker compose --profile web up -d --build --wait
```

Acesse a web em <http://localhost:5173> e o Swagger em <http://localhost:8080/swagger-ui.html>. O Compose fornece as variáveis de ambiente. Para personalizar portas ou credenciais, copie `.env.example` para `.env` antes de iniciar os serviços. Use apenas credenciais fictícias no ambiente local.

O Compose usa a API real para estudos, protocolo, candidatos e acompanhamento. O seletor do painel e do relatório (`VITE_PAINEL_API`) ainda não está no Compose, então essas telas ficam simuladas nele; para usá-las com o backend, execute a web fora do Docker com `VITE_PAINEL_API=real` no `web/.env`, como descrito no [guia de execução web](docs/execucao/guia-execucao-web.md).

### Credenciais fictícias para demonstração

| Perfil | E-mail | Senha |
|---|---|---|
| Administrador | `admin@clinicalstudypb.test` | `Demo@123` |
| Pesquisador | `pesquisador@clinicalstudypb.test` | `Demo@123` |
| Coordenador | `coordenador@clinicalstudypb.test` | `Demo@123` |
| Participante | `participante@clinicalstudypb.test` | `Demo@123` |

Essas contas são exclusivas para demonstração local. A migração V4 cria os dados iniciais. A senha de login é diferente da senha de conexão com o PostgreSQL.

Quando as três contas necessárias (pesquisador, coordenador e participante) estão ativas e possuem os e-mails e perfis originais da V4, a migração V13 prepara o **Estudo de Demonstração do Participante**, em execução, com uma participação ativa para a conta de participante acima. A carga inclui uma visita realizada e duas visitas futuras, sem confirmações de presença ou solicitações pendentes inicialmente. Assim, é possível consultar os estudos e as visitas pela API sem cadastrar manualmente os dados de recrutamento e acompanhamento.

Se alguma dessas contas não for encontrada com o e-mail e o perfil esperados ou estiver inativa, a V13 emite um aviso no log e não insere os dados de demonstração. Os usuários e os demais registros existentes são preservados. Nesse caso, a migração é concluída sem a carga; corrigir as contas posteriormente ou reiniciar o backend não executa a V13 novamente.

As datas são calculadas no momento da aplicação da V13, no fuso `America/Recife`. Reiniciar o backend não renova as datas nem restaura os registros alterados durante os testes. Consulte o [guia de execução mobile](docs/execucao/guia-execucao-mobile.md) para usar a conta de demonstração.

> As subseções seguintes descrevem como executar cada componente fora do Docker. No Linux, acrescente `sudo` aos comandos Docker se sua instalação exigir isso.

### Executar os componentes separadamente


#### BD
Para iniciar somente o banco via Docker, na raiz do repositório:

```bash
docker compose up -d --wait db
```

#### Backend
Para executar o backend fora do Docker, configure as variáveis de conexão. Em Linux/macOS, na raiz do repositório:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/clinicalstudypb
export SPRING_DATASOURCE_USERNAME=clinicalstudypb
export SPRING_DATASOURCE_PASSWORD='clinicalstudypb_dev'
cd backend
./mvnw spring-boot:run
```

No PowerShell, defina as mesmas variáveis com `$env:NOME_DA_VARIAVEL="valor"` e execute `.\mvnw.cmd spring-boot:run` dentro de `backend/`.


#### Web
Para executar a web fora do Docker, em outro terminal:

```bash
cd web
npm ci
npm run dev
```

Acesse <http://localhost:5173>. O backend precisa estar ativo para autenticação e para os serviços configurados para usar a API real.


#### Mobile
Para executar o aplicativo, abra um emulador Android ou conecte um celular com Expo Go:

```bash
cd mobile
npm ci
npx expo start --android
```

Em um dispositivo físico, use `npx expo start` e leia o QR code com Expo Go. O aplicativo consome a API pelo endereço de `EXPO_PUBLIC_API_URL`; sem a variável, usa `http://10.0.2.2:8080` no emulador Android. Para entrar, use a conta de participante acima. O [guia de execução mobile](docs/execucao/guia-execucao-mobile.md) explica como apontar um celular físico para o backend. Consulte o [guia de execução com Docker](docs/execucao/execucao-docker.md) para detalhes de configuração, logs e solução de problemas.

---

## Testes, cobertura e evidências


Os resultados abaixo são os registrados nas evidências de cada release. É importante ressaltar que são execuções distintas e não devem ser somadas como se fossem uma única rodada de testes.

### Release 2

| Módulo | Resultado registrado | Evidência |
|---|---|---|
| Backend | 1.073 testes aprovados na Release 2 (950 da suíte padrão e 123 de integração), sem falhas. Cobertura JaCoCo de 98,58% das linhas e 98,42% das linhas dos services. | [Suíte](releases/release2/evidencias/backend/spring/testes-spring-suite-completa-release2.png) e [JaCoCo](releases/release2/evidencias/backend/jacoco/cobertura-jacoco-release2.png) |
| Web | 822 testes em 53 arquivos, com 99,53% das linhas cobertas, e 8 cenários E2E com Playwright. | [Execução](releases/release2/evidencias/web/62-senha-testes.png), [cobertura](releases/release2/evidencias/web/63-senha-cobertura.png) e [E2E](releases/release2/evidencias/web/e2e/07-e2e-execucao.png) |
| Mobile | 124 testes Jest em 11 suítes, com 88,21% das linhas, e 4 fluxos E2E com Maestro (login, confirmação de presença, reagendamento e retirada). | [Jest](releases/release2/evidencias/mobile/62-mobile-jest-cobertura-geral-124-testes.png) e [Maestro](releases/release2/evidencias/mobile/47-rf20-maestro-retirada-sucesso.png) |
| API | Coleção Postman das Releases 1 e 2 com 270 requisições e 499 testes, zero falhas, e 41 cenários manuais no Swagger. | [Relatório Postman](releases/release2/evidencias/backend/postman/relatorio-execucao.md) |
| Regressão | Postman, web, mobile e E2E executados em ambiente limpo, com o banco recriado, todos sem falhas. | [Relatório da regressão](releases/release2/evidencias/regressao/regressao-ambiente-limpo.md) |

O detalhamento por teste está na [tabela de testes da Release 2](releases/release2/evidencias/tabela-de-testes.md).

Para executar o E2E da web (Playwright), com o backend ativo e sem o perfil `web` do Docker em execução, use `cd web`, `npm ci`, `npx playwright install chromium` e `npm run e2e`. Os detalhes estão no [guia de execução web](docs/execucao/guia-execucao-web.md).

### Release 1

| Módulo | Resultado registrado | Evidência |
|---|---|---|
| Backend | 272 testes na validação de 05/11/2026, sem falhas, erros ou testes ignorados. | [Execução dos testes](releases/release1/evidencias/backend/spring/testes-backend.png) |
| Backend | 97% de cobertura geral de linhas JaCoCo. Os serviços de recrutamento alcançaram 95% e os de estudos, 96%, acima do mínimo de 80% exigido para o código de negócio. | [Relatório de cobertura JaCoCo](releases/release1/evidencias/backend/jacoco/cobertura-jacoco.png) |
| Web | 414 testes em 28 arquivos, com 99,23% de cobertura, medidos na branch web antes do PR #39. | [Execução](releases/release1/evidencias/web/26-rf05-07-testes.png) e [cobertura](releases/release1/evidencias/web/27-rf05-07-cobertura.png) |
| Mobile | 6 testes Jest passando; a aplicação também foi executada e navegada no emulador Android. | [Testes Jest](releases/release1/evidencias/mobile/Release1_Mobile_Jest_6_Testes_Passando.png) e [relatório de execução](releases/release1/evidencias/mobile/teste-mobile-sprint2.md) |
| API | Coleção Postman com 102 testes e zero falhas, conforme relatório da Release 1. | [Relatório Postman](releases/release1/evidencias/backend/postman/relatorio-execucao.md) |

A meta de cobertura do backend é de no mínimo 80% das linhas do código de negócio. Para executar a suíte padrão e verificar a cobertura JaCoCo, use JDK 21 dentro da pasta `backend/`:

```bash
cd backend
./mvnw -B verify
```

Os testes de persistência `*IT` usam PostgreSQL exclusivo para testes. Para executá-los, inicie o banco descartável a partir da raiz:

```bash
docker compose --profile test up -d --wait db-test
```

Configure `CLINICALSTUDYPB_TEST_DB_URL`, `CLINICALSTUDYPB_TEST_DB_USER` e `CLINICALSTUDYPB_TEST_DB_PASSWORD` para o banco `clinicalstudypb_test`, disponível por padrão na porta `5433`. Depois, em `backend/`, execute:

```bash
./mvnw -B clean '-Dtest=*Test,*IT' verify
```

Ao terminar, pare o banco de testes:

```bash
docker compose --profile test stop db-test
```

Não use o banco de desenvolvimento para testes de persistência. As instruções detalhadas estão nos guias de [configuração do protocolo](docs/api/configuracao-protocolo.md) e [consentimento e inclusão](docs/api/consentimento-inclusao.md).

O GitHub Actions executa três jobs em todo pull request e em todo push na `main`: backend (build, testes e cobertura), web (testes, cobertura e build) e mobile (testes de componentes). Na entrega da Release 1, os jobs não foram iniciados pelo GitHub devido a um problema de cobrança da conta, e os resultados daquela release foram verificados antes desse impedimento. Na Release 2, os jobs voltaram a executar normalmente em todo pull request e em todo push na `main`.

---

## Documentação da API

Com o backend em execução:

- [Swagger UI](http://localhost:8080/swagger-ui.html)
- [Contrato OpenAPI em JSON](http://localhost:8080/v3/api-docs)
- [Contrato OpenAPI em YAML](http://localhost:8080/v3/api-docs.yaml)

O Swagger documenta as operações disponíveis no backend. Para instruções sobre autenticação, CSRF e permissões, consulte o [guia OpenAPI](docs/api/openapi.md).

---

## Releases

| Release | Sprints | Documentação |
|---|---|---|
| Release 1 | 1 e 2 | [README da Release 1](releases/release1/README.md) |
| Release 2 | 3 e 4 | [README da Release 2](releases/release2/README.md) |
| Release 3 | 5 e 6 | [README da Release 3](releases/release3/README.md) |

Cada `README` de release registra o objetivo, os requisitos, o estado de implementação daquela entrega, suas evidências, os resultados de testes e o processo de desenvolvimento.

---

## Autores

<table>
  <tr>
    <td align="center">
      <a href="https://github.com/gabiandradeal">
        <img src="https://github.com/gabiandradeal.png" width="100" alt="Foto da Gabriela"/><br />
        <sub><b>Gabriela Andrade</b></sub>
      </a>
    </td>
    <td align="center">
      <a href="https://github.com/georiSamuel">
        <img src="https://github.com/georiSamuel.png" width="100" alt="Foto do Georis"/><br />
        <sub><b>Georis Samuel</b></sub>
      </a>
    </td>
    <td align="center">
      <a href="https://github.com/Horlanlacerda">
        <img src="https://github.com/Horlanlacerda.png" width="100" alt="Foto do Horlan"/><br />
        <sub><b>Horlan Lacerda</b></sub>
      </a>
    </td>
    <td align="center">
      <a href="https://github.com/SuelleMaciel">
        <img src="https://github.com/SuelleMaciel.png" width="100" alt="Foto da Suelle"/><br />
        <sub><b>Suelle Maciel</b></sub>
      </a>
    </td>
    <td align="center">
      <a href="https://github.com/Sinddylnn">
        <img src="https://github.com/Sinddylnn.png" width="100" alt="Foto da Sinddy"/><br />
        <sub><b>Sinddy Lorranny</b></sub>
      </a>
    </td>
    <td align="center">
      <a href="https://github.com/luizmouradc">
        <img src="https://github.com/luizmouradc.png" width="100" alt="Foto do Luiz"/><br />
        <sub><b>Luiz Moura</b></sub>
      </a>
    </td>
  </tr>
</table>
