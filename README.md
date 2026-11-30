# TED Programas e Bibliografia

Microsserviço de programas das disciplinas, assuntos, bibliografia e aprovação.
Registra-se no Eureka como `programas-service`. Preserva os endpoints e o formato de resposta
do pacote `programa` da primeira etapa.

## Dependências

| Serviço | Uso | Se estiver fora do ar |
| --- | --- | --- |
| `identidade-service` | Validar sessão, perfis e CSRF | 503 |
| `disciplinas-service` | Validar disciplina e pré-requisitos ativos | 503 |
| `cursos-service` | Validar curso, centro e IES; identificar o coordenador | 503 |
| `docentes-service` | Validar vínculo e situação do autor ou revisor | 503 |

O banco próprio guarda programas, assuntos, referências e IDs dos pré-requisitos, sem acessar os bancos dos outros serviços. `disciplinas-service` ainda precisa implementar `GET /internal/disciplinas/{id}` com `id`, `cursoId`, `status` e `ativo` para habilitar cadastros e análises.

## Executar

No `ted-infra`: `python3 scripts/ted.py iniciar`. Isoladamente:

```bash
cp .env.example .env
# Preencha SPRING_DATASOURCE_PASSWORD e TED_INTERNAL_TOKEN.
./gradlew bootRun
```

Porta padrão `8087`. O cookie `JSESSIONID` é validado na Identidade; escritas exigem CSRF.

## Endpoints públicos (pelo Gateway)

| Método e caminho | Acesso |
| --- | --- |
| `GET /api/programas-disciplinas/{id}` | Autenticado; rascunhos restritos ao centro |
| `GET /api/programas-disciplinas/disciplina/{disciplinaId}` | Autenticado |
| `GET /api/programas-disciplinas/meus` | Autenticado |
| `GET /api/programas-disciplinas/validados` | Autenticado |
| `GET /api/programas-disciplinas/aguardando` | ADMINISTRADOR ou COLABORADOR |
| `POST /api/programas-disciplinas` | ADMINISTRADOR ou USUARIO |
| `PUT /api/programas-disciplinas/{id}` | Autor ou ADMINISTRADOR |
| `DELETE /api/programas-disciplinas/{id}` | Autor ou ADMINISTRADOR; inativa |
| `PATCH /api/programas-disciplinas/{id}/iniciar-analise` | Coordenador do centro ou ADMINISTRADOR |
| `PATCH /api/programas-disciplinas/{id}/aprovar` | Coordenador do centro ou ADMINISTRADOR |
| `PATCH /api/programas-disciplinas/{id}/reprovar` | Coordenador do centro ou ADMINISTRADOR; exige justificativa |

Cada disciplina tem no máximo um programa. Ele contém duas unidades de assuntos, três referências básicas e cinco complementares. Assuntos normalizados não podem se repetir. O status começa em `AGUARDANDO` e pode passar por `EM_ANALISE` antes de `VALIDADO` ou `INVALIDADO`; um docente não revisa o próprio programa. Contrato público em `contracts/programas.openapi.yaml`.

## Endpoints internos (fora do Gateway)

Exigem `X-TED-Internal-Token` e servem à composição de relatórios.

| Método e caminho | Retorno |
| --- | --- |
| `GET /internal/programas-disciplinas/{id}` | Programa por ID |
| `GET /internal/programas-disciplinas/validados` | Programas aprovados |
| `GET /internal/programas-disciplinas/por-autor?usuarioId=` | Programas do autor |

## Migração dos dados da primeira etapa

Copie `programa_disciplina`, `programa_pre_requisito`, `assunto_programa` e `referencia_bibliografica` preservando IDs. Importe primeiro programas, depois as tabelas dependentes, e reajuste as sequências de IDs. Valide as referências a disciplinas e usuários antes de liberar escrita. A migração não é automática.

## Testes

```bash
./gradlew test
```
