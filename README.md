# Obra360

**Da planta à gestão da execução da obra.**

O Obra360 é uma plataforma web corporativa para organizar informações e rotinas de construtoras e equipes de obra. O projeto reúne, em um só ambiente, cadastros, planejamento, execução, suprimentos, documentos e acompanhamento operacional, com acesso separado por empresa e permissões de usuário.

## O problema que o projeto busca resolver

Em muitas obras, as informações ficam espalhadas entre planilhas, conversas, e-mails, arquivos e sistemas que não compartilham os mesmos dados. Isso dificulta descobrir qual é a versão correta, quem é responsável por uma tarefa, se um material foi recebido ou consumido e em que situação está cada serviço. A fragmentação também aumenta lançamentos repetidos e torna mais difícil reconstruir o histórico de uma decisão.

O Obra360 busca reduzir esse desencontro ligando as informações ao contexto da empresa, do projeto e da operação. A proposta é dar às equipes um lugar comum para registrar o trabalho e acompanhar o que aconteceu, com permissões adequadas ao papel de cada pessoa.

## O que a plataforma faz

- **Organiza empresas e acessos:** contas, convites e permissões por perfil, com dados separados por empresa.
- **Acompanha projetos e equipes:** responsáveis, prazos, equipes, etapas de cronograma e ordens de serviço.
- **Conecta suprimentos à execução:** fornecedores, cotações, requisições, pedidos, materiais, entradas e saídas de estoque e consumo por ordem.
- **Centraliza registros da obra:** documentos versionados, ocorrências de qualidade e segurança, contratos, unidades e atendimentos de garantia, conforme os módulos disponíveis.
- **Apoia áreas internas:** recursos humanos administrativos, auditoria de operações e funções financeiras e de compras com escopo delimitado.
- **Dá acesso controlado a participantes externos:** portais e vínculos para clientes e parceiros, onde configurados e autorizados pela empresa.
- **Oferece ferramentas de planta:** edição e consulta de modelos 2D/3D e revisões, com limites descritos em [Modelador](docs/MODELADOR.md). Não substitui projeto executivo, cálculo estrutural ou aprovação profissional.
- **Registra atividade e atualizações:** trilha de auditoria e notificações para eventos cobertos pelos fluxos implementados.

## Como isso ajuda no dia a dia

Um administrador configura a empresa e os perfis de acesso. A equipe cadastra um projeto, define responsáveis e vínculos operacionais e acompanha cronograma, ordens de serviço, documentos e materiais. Quando há uma movimentação ou alteração suportada, o sistema persiste o registro e mantém informações para consulta e auditoria. Cada pessoa acessa apenas as telas e operações permitidas ao seu perfil.

Essa centralização ajuda a responder perguntas práticas: **o que está em andamento, quem está responsável, quais materiais foram movimentados e qual histórico está registrado?** A plataforma fornece estrutura para acompanhar esses dados; a qualidade dos resultados depende dos cadastros, da configuração e do uso feito pela empresa.

## Para quem

O sistema foi pensado para construtoras, incorporadoras e equipes envolvidas na gestão de obras: administração, engenharia, arquitetura, gerência de obra, equipes de campo, compras, almoxarifado, financeiro e recursos humanos. Clientes e outros parceiros podem receber acesso limitado aos dados que a empresa compartilhar com eles.

## Estado e limites do projeto

O Obra360 está em desenvolvimento e preparação de piloto. Parte dos fluxos principais já usa API e persistência em banco; telas históricas e modo de demonstração também existem e não devem ser confundidos com operações reais. Nem todo módulo tem o mesmo nível de integração ou validação.

O modo local padrão usa um banco H2 persistente. PostgreSQL, serviços externos como Google, e-mail, IA e SEFAZ dependem de configuração e validação próprias; a presença de código ou de variáveis de ambiente não comprova que um serviço remoto esteja ativo. O projeto ainda precisa de validação no ambiente de destino e aceite operacional de uma empresa antes de ser tratado como uma implantação comercial concluída. Os limites e procedimentos estão descritos nos guias abaixo.

## Tecnologias

Interface em React e TypeScript; API em Java 21 com Spring Boot; persistência relacional por JPA e migrações Flyway em PostgreSQL, além do perfil H2 para desenvolvimento local. O modo padrão consulta o banco de dados; os dados de demonstração só aparecem quando habilitados explicitamente.

O diagnóstico da arquitetura atual, os limites entre camadas e o roteiro de evolução incremental estão em [Avaliação de arquitetura](docs/ARQUITETURA-CLEAN.md).

Autores: João Pedro e Marcos Henrique. O material acadêmico anterior está preservado em [docs/README-legado.md](docs/README-legado.md), como histórico; suas afirmações de integrações e conformidade não descrevem o estado atual.

Controle de sessões, convites, limites, exportação privada e atendimento estão descritos em [Preparação comercial](docs/COMERCIALIZACAO.md), junto às pendências para contratação e operação com clientes reais. Não há cobrança automática nem aceite de cliente real comprovado.

A interface conectada alterna entre os temas **Claro e Escuro** com um toque no botão de sol ou lua, com preferência salva no navegador e layout adaptável a celular, tablet e desktop. Uso e dimensões testadas estão em [Aparência e responsividade](docs/APARENCIA-RESPONSIVIDADE.md). A cobertura por perfil, os processos testados e os limites da confirmação estão em [Validação funcional](docs/VALIDACAO-FUNCIONAL.md). `npm run test:roles` percorre os quinze perfis nos dois temas e verifica a matriz de permissões da API em base isolada.

## Executar a instalação local

Pré-requisitos: Node.js 20.19+ ou 22.12+, Java 21 e Maven no PATH.

```powershell
npm ci
npm run configurar:seguranca-local
npm run dev
```

O comando inicia a API em `127.0.0.1:8080`, aguarda o banco ficar disponível e inicia a interface em `http://localhost:3000`. Mantenha o terminal aberto. Ctrl+C encerra os processos iniciados pelo comando. As portas 8080 e 3000 precisam estar livres.

No primeiro acesso, cadastre os dados reais da empresa e a conta de administrador. Não existe senha padrão nem usuário de demonstração no modo real. A senha deve ter pelo menos 12 caracteres. O CNPJ é registrado como informado; não há consulta cadastral à Receita Federal.

O banco H2 persistente é criado em `obra360-backend/data/obra360.mv.db`. Esse diretório não entra no Git. Faça cópias de segurança com a aplicação encerrada. Não apague o diretório para reiniciar a aplicação: isso apaga os cadastros. O perfil `dev` usa H2 em memória e destina-se aos testes; o perfil `local` usa arquivo e é iniciado por `npm run dev`.

A mensageria de ordens de serviço utiliza Apache Kafka com outbox persistida: uma nova OS gera uma notificação para o encarregado da equipe, com reenvio e proteção contra duplicação. Configure `MESSAGING_ENABLED=true` e `KAFKA_BOOTSTRAP_SERVERS=127.0.0.1:9092` no arquivo local `obra360-backend/.env`. Nesse modo, `npm run dev` também inicia o broker local se a porta 9092 estiver livre. Veja os procedimentos e limites em [docs/MENSAGERIA.md](docs/MENSAGERIA.md).

Após entrar, abra **Usuários**, cadastre um usuário com perfil **ENGENHEIRO** ou **GERENTE OBRA** e crie o empreendimento selecionando esse responsável. O cadastro de usuários pertence sempre à empresa autenticada.

A tela de acesso oferece escolha de perfil por nível, e-mail, senha e Google. O perfil escolhido deve corresponder ao cadastro. A opção automática identifica o perfil da conta. Use o ícone de olho para mostrar ou ocultar a senha. O login por Google requer GOOGLE_CLIENT_ID configurado e uma conta vinculada.

## O que está integrado ao banco

- Configuração inicial de empresa e administrador, uma única vez em uma base vazia.
- Login com senha BCrypt, token assinado e verificação de conta ativa.
- Cadastro e edição de usuários e empreendimentos por perfis autorizados; desativação de contas e alteração de senha com invalidação das sessões anteriores.
- Consultas paginadas de empreendimentos, estoque, documentos, cronograma, qualidade, equipes, ordens, contratos, cotações, unidades, garantias e auditoria.
- Restrição por empresa e controle de acesso às consultas administrativas e financeiras.
- Cadastro de equipes, materiais, fornecedores, contratos, ordens, etapas de cronograma, ocorrências, unidades, cotações e chamados de garantia.
- Entradas e saídas de estoque, consumo de materiais por ordem e encerramento de ordens com transações, validação de saldo e controle de repetição de operações.
- Envio, download e novas versões de documentos locais (até 20 MB por arquivo).
- Resumo de ordens abertas/atrasadas, materiais abaixo do mínimo e custo de consumo calculado a partir dos custos unitários cadastrados.
- Eventos de auditoria para os novos cadastros, movimentações e alterações de situação, vinculados ao usuário e à empresa.

As consultas exibem os registros efetivamente existentes. Banco vazio produz tela vazia; erro de API produz erro visível. As operações disponíveis dependem do perfil. Clientes, fornecedores, corretores, locadores e investidores possuem portais com dados limitados aos vínculos concedidos pelo administrador. Veja o percurso completo em [docs/OPERACAO.md](docs/OPERACAO.md).

O backend antigo continha endpoints sem isolamento suficiente. Eles estão bloqueados por padrão; o modo real usa `/api/v1/workspace/**`. Consumidores externos dos endpoints antigos precisarão ser migrados para os contratos seguros. Os serviços e telas históricos foram preservados para revisão e demonstração.

## Integrações e limites de ativação

Google, IA e consulta SEFAZ têm conectores implementados; sua ativação e validação real dependem das credenciais e contas. IFC e portais externos estão disponíveis. Veja [docs/INTEGRACOES.md](docs/INTEGRACOES.md). Sincronização Supabase não foi implementada. Validar o dígito da NF-e não comprova autorização fiscal. O projeto não possui certificação de conformidade LGPD/ISO/NR nem auditoria externa.

O armazenamento de documentos é local, em `obra360-backend/data/documentos`. A auditoria grava os eventos no banco relacional. Quando `OBRA360_AUDIT_MONGODB_URI` está definida, o backend sincroniza uma cópia para consulta no MongoDB. A auditoria não oferece garantia de imutabilidade. Os listeners Kafka históricos ficam desabilitados.

## PostgreSQL e execução fora do computador local

O perfil padrão é `local`. Para usar PostgreSQL, ative explicitamente um perfil de produção e configure no ambiente do processo Java:

```text
SPRING_PROFILES_ACTIVE=prod
SPRING_DATASOURCE_URL=jdbc:postgresql://HOST:5432/obra360_db
SPRING_DATASOURCE_USERNAME=USUARIO
SPRING_DATASOURCE_PASSWORD=SENHA
JWT_SECRET=SEGREDO_ALEATORIO_COM_PELO_MENOS_32_BYTES
```

Execute a API a partir de `obra360-backend` com `mvn spring-boot:run`. As migrações Flyway são usadas em PostgreSQL; o perfil local usa a geração de schema do Hibernate. As quatorze migrações foram validadas em PostgreSQL temporário real; o ambiente de destino ainda precisa ser validado antes da publicação. Uma migração de H2 para PostgreSQL requer exportação/importação planejada; trocar o perfil não transfere dados.

A instalação inicial pública fica desabilitada no perfil de produção. Se uma base PostgreSQL estiver vazia, habilite `SETUP_ENABLED=true` somente durante uma configuração supervisionada, com acesso restrito, e desabilite depois. Uma base que já tenha empresa ou usuário não permite reabrir o cadastro inicial.

Os tokens locais expiram em uma hora e são invalidados ao reiniciar a API quando `JWT_SECRET` não estiver definido. Eles ficam no sessionStorage do navegador, não em um usuário simulado no localStorage. Não compartilhe os arquivos do banco ou segredos no Git.

O frontend usa `VITE_API_URL=/api`; o Vite encaminha essas chamadas para a API local. Para desenvolver somente a interface: `npm run dev:frontend`. Para publicar, gere `npm run build`, sirva `dist` e configure um proxy `/api` para o backend com HTTPS. O JAR não publica os bundles antigos da demonstração.

## Validação

```powershell
npm run build
npm test
npm run test:backup
npm run test:integrated
npm run test:postgres
npm audit
```

```powershell
cd obra360-backend
mvn test --batch-mode
```

Os testes Playwright padrão verificam a interface com respostas HTTP controladas. A suíte integrada inicia uma API na porta 8081 e um frontend na 4175, com H2 em memória e documentos sob `target/e2e-documents`; ela percorre a instalação, cadastros, entrada e consumo de estoque, encerramento de ordem, download de documento e troca de senha sem mocks HTTP. A suíte Java testa também concorrência de baixas, idempotência, permissões e as migrações V1 a V14 em banco H2 isolado. Os dados desses testes não são inseridos na instalação local.

Para executar apenas o histórico demonstrativo: `npm run dev:demo`. A faixa superior identifica que os dados são fictícios. `npm run test:demo` executa a suíte legada separadamente; seus resultados não comprovam integrações externas.

Veja [docs/AUDITORIA.md](docs/AUDITORIA.md) para os achados, correções e limitações de verificação.

## Recursos humanos

Área operacional de RH disponível para SUPER_ADMIN e RH: funcionários, departamentos/cargos, ponto, férias/afastamentos, benefícios, folha manual, treinamentos/exames e recrutamento. Veja [docs/RH.md](docs/RH.md) para uso e limites. Não inclui cálculo tributário ou envio ao eSocial.

O RH também possui documentos privados versionados e histórico funcional com justificativa das mudanças salariais, de cargo, vínculo, jornada e alocação.

## Modelador 2D/3D real

Vários modelos por obra, pavimentos, paredes, lajes, pilares, portas e janelas com medidas em metros, planta editável e vista 3D. O banco guarda revisões; cópias, restauração e exportação/importação JSON são disponíveis conforme perfil. Veja [docs/MODELADOR.md](docs/MODELADOR.md) para uso e limites.

## Homologação persistida

A instalação local foi preenchida, a pedido, com empresa e contas de teste identificadas como HOMOLOGACAO. Os dados estão no banco, mas não representam pessoas/empresas reais. Acesse as credenciais em ACESSO-HOMOLOGACAO.local (ignorado pelo Git). Consulte [docs/HOMOLOGACAO.md](docs/HOMOLOGACAO.md). O diagnóstico administrativo está em Qualidade dos dados.

## Primeira versão comercial

O escopo inicial é gestão de obras: projetos, equipes, OS, compras, estoque, documentos, RH administrativo e plantas. O roteiro e os critérios de aceite estão em [docs/PILOTO-COMERCIAL.md](docs/PILOTO-COMERCIAL.md). O produto usa armazenamento local e login sem autenticação em duas etapas. Testes automatizados não substituem o aceite de uma empresa real.

## Operação local preparada

Inicie com `npm run dev`, consulte `npm run diagnostico:local` e acompanhe com `npm run monitorar:local`. O guia de inicialização, encerramento, backup, recuperação e treinamento está em [docs/OPERACAO-LOCAL.md](docs/OPERACAO-LOCAL.md).

## Gestão financeira e compras (15/11/2026)

Orçamentos revisados, contas a pagar/receber, baixas, estornos, conciliação CSV, pedidos com vários materiais, entregas parciais e devoluções. Veja [o guia de operação](docs/GESTAO-FINANCEIRA-E-COMPRAS.md) para permissões, limites e preparação trabalhista mantida desativada.

## Auditoria de carga, integridade e segurança

A atualização para Spring Boot 4 e os bloqueios de entrega estão registrados na [validação corporativa atualizada](docs/VALIDACAO-CORPORATIVA-2026-11-15.md). Para preparar uma instalação, siga [o procedimento de entrega](docs/ENTREGA-CORPORATIVA.md).

Consulte [os resultados e as pendências conhecidas](docs/AUDITORIA-2026-11-15.md). Execute `npm run test:stress` para o laboratório isolado de carga e `npm run audit:java` para consultar avisos das dependências do JAR compilado. A auditoria Java retorna erro enquanto houver avisos; os testes não certificam funcionamento perfeito nem substituem o aceite operacional.

## Consolidação operacional

Consulte os guias de [mensageria e recuperação](docs/MENSAGERIA.md), [painel de falhas](docs/MENSAGERIA-PAINEL.md), [atendimento paginado](docs/ATENDIMENTO-PAGINACAO.md), [limites de uso e armazenamento por empresa](docs/LIMITES-DE-USO.md) e [exportações recuperáveis](docs/EXPORTACAO-RECUPERAVEL.md). Os controles mantêm o armazenamento local; a instalação suporta um escritor por diretório de arquivos. Integrações externas continuam dependendo de configuração e homologação próprias.

O [roteiro de preparação local](docs/PREPARACAO-LOCAL-2026-11-20.md) reúne os cenários do piloto, responsáveis por papel, operação e critérios de homologação dos provedores. A [revisão interna de segurança](docs/REVISAO-SEGURANCA-LOCAL-2026-11-20.md) registra as correções e os limites da avaliação; o aceite real e a avaliação independente permanecem etapas externas.
