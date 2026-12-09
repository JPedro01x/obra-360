# Estado da publicação e do piloto — 9 de dezembro de 2026

## Situação observada

| Item | Evidência observada | O que comprova |
| --- | --- | --- |
| Código publicado | `main` no commit `5c82df63da3a5c1fa2b53df4a5e0a372fd47612a` | O código do ícone PWA está no repositório. |
| Serviço web | Render marcou o deploy desse commit como `Live` e exibiu a URL `https://obra360-demo-0mzn.onrender.com`. | A aplicação iniciou e passou pelo health check do Render naquela publicação. |
| PostgreSQL | Nos logs de inicialização do mesmo deploy, o Hikari conectou ao Neon e o Flyway validou 48 migrações. | A aplicação abriu conexão e validou o esquema durante a inicialização. Não comprova backup, restauração nem teste funcional completo. |
| MongoDB | Nos logs do mesmo deploy, o driver encontrou o primário do conjunto Atlas. | Houve conexão do driver durante a inicialização. Não comprova cobertura correta da auditoria nem recuperação do banco. |
| Manifesto PWA | A URL publicada `/manifest.json` retornou referências aos ícones PNG de 192 e 512 px, ao ícone maskable e ao ícone Apple. | Os metadados publicados apontam para a nova marca. A instalação em aparelhos reais ainda precisa ser conferida. |

O serviço está **publicado e acessível**, mas o nome `obra360-demo`, o plano gratuito do Render e a ausência de aceite de cliente registrada caracterizam esta instância como demonstração/piloto técnico. `Live` significa que o serviço iniciou; não é certificação de produção, disponibilidade contratada ou aceite comercial.

## Pendências antes de operar com cliente

1. **Piloto funcional:** selecionar uma empresa participante e dados autorizados; executar os cenários de [PILOTO-COMERCIAL.md](PILOTO-COMERCIAL.md), registrar evidências reais e corrigir os resultados reprovados. O modelo de aceite continua pendente até ser preenchido por responsáveis reais.
2. **Recuperação:** obter cópia de segurança dos dados e documentos do ambiente hospedado e demonstrar restauração em ambiente isolado. Guardar duração, verificações e resultado sem incluir segredos no relatório.
3. **Disponibilidade e capacidade:** decidir se o plano gratuito atende ao piloto, medir as operações esperadas e definir capacidade, alertas, responsáveis, retenção de logs e resposta a incidentes. O plano gratuito pode suspender a instância após inatividade.
4. **Segurança e privacidade:** executar revisão independente, tratar achados, revisar contratos e avisos com os responsáveis jurídicos, e definir retenção e atendimento de solicitações de titulares.
5. **Integrações:** homologar cada provedor exigido pelo escopo contratado (por exemplo, envio e recuperação por e-mail). A conexão de banco observada não demonstra que todas as integrações estejam configuradas.
6. **Aceite de interfaces:** instalar o PWA em dispositivos-alvo e conferir ícone, abertura, autenticação, permissões, navegação e comportamento offline que for anunciado.
7. **Operação comercial:** definir empresa provisionada, administrador responsável, suporte, treinamento, limites, preço e responsabilidades. O cadastro de empresas continua sendo uma operação de servidor, não um autoatendimento público.

## Limites do produto a comunicar

- O modelador aceita geometrias IFC trianguladas dentro dos limites documentados, mas não oferece autoria BIM completa nem validação normativa, estrutural ou responsabilidade técnica. A vista 2D de malhas IFC usa contorno simplificado.
- O RH é administrativo; não calcula folha trabalhista nem transmite eSocial.
- As integrações fiscais e financeiras têm o escopo descrito em [COMERCIALIZACAO.md](COMERCIALIZACAO.md); não apresentar consulta de protocolo como emissão de NF-e.
- Logs de auditoria cobrem ações selecionadas. Não são uma trilha imutável nem registram toda leitura, requisição ou falha. Ver [OBSERVABILIDADE.md](OBSERVABILIDADE.md).

## Documentação de implantação

O procedimento de Docker Compose em [OPERACAO-PRODUCAO.md](OPERACAO-PRODUCAO.md) descreve uma opção de instalação própria, distinta da instância hospedada no Render com PostgreSQL Neon e MongoDB Atlas. Os dois caminhos têm configurações, responsabilidades e evidências de recuperação diferentes; não reutilizar as instruções do Compose como prova de validação do Render.

Este registro é uma fotografia da publicação de 9 de dezembro de 2026. Não valida configurações secretas, conteúdo dos bancos, dados de clientes, continuidade, restauração ou aceite humano.
