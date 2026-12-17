# Clean Architecture completa — desenho de migração

## Objetivo

Migrar o backend monolítico do Obra360 para Clean Architecture em todos os módulos, sem alterar os contratos HTTP, as regras de negócio, a autorização multiempresa, o esquema do PostgreSQL ou os eventos consumidos pelos clientes e integrações.

## Estado encontrado

- A aplicação já separa parcialmente os pacotes `domain`, `application` e `infrastructure`.
- Foram encontrados 46 controladores; 25 têm referências diretas à persistência.
- Dos 54 arquivos em `application`, 44 importam Spring ou APIs de persistência.
- Existem fronteiras verificáveis em alguns fluxos, mas ainda há repositórios Spring Data e serviços de infraestrutura dentro de `domain`/`application`.
- O backend é um monólito Spring Boot. A migração não o transforma em microsserviços.

## Arquitetura-alvo

1. **Domínio (`domain`)**: modelos e regras de negócio independentes de Spring, JPA, HTTP, MongoDB, Kafka e detalhes de infraestrutura.
2. **Aplicação (`application`)**: casos de uso e portas de entrada/saída. A aplicação depende do domínio e de contratos próprios; não importa infraestrutura, entidades JPA ou APIs de framework.
3. **Adaptadores de entrada (`adapter/in`)**: REST/controllers, consumidores de eventos e tarefas agendadas. Traduzem entrada externa para comandos/consultas e chamam casos de uso.
4. **Adaptadores de saída (`adapter/out`)**: persistência SQL/Mongo, mensageria, arquivos, e-mail, Google, SEFAZ e demais provedores. Implementam portas de saída e convertem modelos para detalhes externos.
5. **Bootstrap (`bootstrap`)**: configuração Spring e composição das implementações, mantendo o framework no limite externo.

Direção permitida: `adapter/in` e `adapter/out` dependem de `application`; `application` depende de `domain`; `domain` não depende de nenhum pacote externo do projeto ou de framework. Controllers não acessam `EntityManager`, `JdbcTemplate`, repositórios JPA ou entidades de persistência. Casos de uso não expõem entidades JPA nem tipos HTTP.

## Compatibilidade e segurança da migração

- Preservar caminhos, métodos, status HTTP, formatos JSON, autenticação, cookies/sessões, escopo de empresa, permissões e semântica dos erros.
- Preservar tabelas e migrações existentes; não executar migração destrutiva de dados como parte da refatoração.
- Manter eventos e integrações com seus nomes, payloads e garantias atuais.
- Migrar um contexto funcional por vez. Cada contexto deve ter testes de caracterização antes da mudança, teste do caso de uso e teste de contrato do adaptador depois.
- Não manter duas implementações de regra ativa indefinidamente. Ao concluir cada contexto, remover os caminhos antigos e os acessos diretos a persistência daquele contexto.
- Não considerar o trabalho concluído enquanto houver exceções de dependência temporárias na lista de permissões arquitetural.

## Verificação obrigatória

- Regra automatizada sobre todo o código de produção impedindo dependências externas no domínio, frameworks/persistência na aplicação e acesso a persistência pelos adaptadores REST.
- Testes unitários das regras e casos de uso sem inicializar Spring.
- Testes de integração dos adaptadores com PostgreSQL e, quando aplicável, Mongo/Kafka, em serviços isolados de teste.
- Testes de contrato que comparem rotas, status, JSON e regras de autorização antes/depois.
- `mvn verify`, build e typecheck do frontend e testes de navegador existentes antes de cada entrega.
- Nenhum deploy ou alteração em banco externo durante a refatoração sem solicitação explícita.

## Fora do escopo

- Alterar telas, contratos de API, regras de produto ou comportamento funcional.
- Trocar Spring Boot, PostgreSQL, MongoDB, Kafka ou o frontend.
- Afirmar que a aplicação está pronta para produção só por ter passado nos testes de arquitetura.

## Critério de conclusão

Todos os módulos e fluxos de produção respeitam as dependências da arquitetura-alvo; as exceções arquiteturais temporárias foram removidas; os testes de contrato e de integração pertinentes passam; e a API e o esquema de dados mantêm compatibilidade comprovada.
