# SPEC — Evolução do all-zip para a plataforma

Dec 8, 2026 · @Sandro Campos

Status: **aprovada em linhas gerais** (fonte CNEFE e atualização da stack). Os detalhes
marcados como proposta e as perguntas da seção 11 ainda dependem do Sandro.

## 1. Objetivo

Transformar o all-zip no serviço de endereços da plataforma (kerberos, ecitizen, all-shop):
base de CEPs correta, **localização por número do imóvel**, busca por proximidade e
geocodificação reversa, com a mesma stack do ecitizen.

O primeiro consumidor é o ecitizen, que precisa localizar solicitações por
geoposicionamento (`ecitizen/docs/specs/SPEC — Uso de base de endereços no eCitizen.md`).

## 2. Decisões

| Data | Decisão |
|------|---------|
| 08/12/2026 | A fonte das coordenadas por imóvel é o **CNEFE do Censo 2022 (IBGE)** |
| 08/12/2026 | Não existe cópia do arquivo original de CEPs com acentos: os logradouros serão recarregados do CNEFE, com o ViaCEP para os CEPs que o CNEFE não cobrir |
| 08/12/2026 | A stack do all-zip será alinhada à do ecitizen (seção 5) |
| 08/12/2026 | Portas locais: Postgres do all-zip fora da porta padrão, na **5433**; API na **8084** |
| 08/12/2026 | Autenticação pelo kerberos feita agora (etapa 5), pedido do Sandro |
| 08/12/2026 | CEPs do CNEFE que não existem na base são criados a partir do CNEFE (Z13 da spec do ecitizen): logradouro e cidade mais frequentes, centro dos endereços, sem bairro (`all-zip.import.cnefe-zip-codes`) |
| 09/12/2026 | CEP fora da faixa de CEP da UF da cidade (erro de digitação na origem) fica na base e sai na API com `suspect: true`; nada é apagado |

## 3. Escopo

**Incluído:** atualização da stack, migração do MariaDB para PostgreSQL com PostGIS,
correção da base, novo contrato da API, importação do CNEFE, geocodificação por número,
geocodificação reversa, busca por proximidade, execução e implantação, testes.

**Fora de escopo:** autenticação entre serviços (etapa 5) depende de mudança no kerberos e
só entra com pedido explícito. Tela ou front-end: o all-zip é só API.

## 4. Situação atual

Lido em 08/12/2026, commit `c30a62a`. Os números foram contados em
`initdb/05-address_searchs.sql` (Git LFS).

| # | Problema | Onde |
|---|----------|------|
| P1 | Logradouros cortados no primeiro caractere acentuado (`'Pra'`, `'Rua Jos'`); o arquivo não tem nenhum byte fora do ASCII | `initdb/05-address_searchs.sql` |
| P2 | Coordenada só por CEP, em texto (`VARCHAR(20)`), presente em 77,2% dos 1.010.042 CEPs | `address_searchs` |
| P3 | CEP inexistente lança `AddressNotFoundException` sem tratamento (provável HTTP 500) | `FindByZipCodeService` |
| P4 | CEP só com hífen (`01001-000`) e busca exata | `JpaAddressRepository` |
| P5 | Busca de logradouro só por igualdade exata, sem paginação | `GET /address?address=` |
| P6 | `GET /address?cep=` grava na base quando o ViaCEP diverge | `ReconcileStreetByZipCodeService` |
| P7 | `GET /city` devolve todas as cidades sem paginação | `CityController` |
| P8 | Sem código IBGE de cidade e UF | `states`, `cities` |
| P9 | `POST /address-point` não devolve o id; não há leitura de pontos | `AddressPointController` |
| P10 | Migration Flyway vazia e fora da pasta configurada (`db/` em vez de `db/migration`) | `resources/db` |
| P11 | Perfil padrão na porta 8080, a mesma do Keycloak | `application.yml` |
| P12 | `Main` força o perfil `development` com `System.setProperty` | `Main.java` |
| P13 | Perfil com nome `prodution` | `application-prodution.yml` |
| P14 | Senha do banco no repositório (perfil `development` e `docker-compose.yml`) | resources, compose |
| P15 | Carga de 86 MB em Git LFS, sem instrução no README | `initdb/` |
| P16 | Nenhum teste; dependência de TestNG sem uso | `pom.xml` |
| P17 | Sem autenticação, sem prefixo de versão nas rotas | toda a API |
| P18 | `StreetReconciliationPolicy` (domínio) usa `@Service` do Spring | `domain` |

## 5. Etapa 0: stack

| Item | Hoje | Alvo (igual ao ecitizen, `ecitizen/docs/stack.md`) |
|------|------|-----------------------------------------------------|
| Java | 21 | 25 LTS |
| Spring Boot | 3.2.1 | 4.1.x |
| Banco | MariaDB 11.4 | PostgreSQL 18 com PostGIS (imagem `postgis/postgis`, tag 18, a confirmar) |
| Servidor web | Undertow | Tomcat. O Spring Boot 4 removeu o suporte ao Undertow |
| Cliente do ViaCEP | WebFlux `WebClient` | `RestClient` (sai a dependência reativa) |
| Build | Maven sem wrapper | Maven 3.9 com wrapper `./mvnw` |
| Testes | TestNG, nenhum teste | JUnit 5, Testcontainers (PostGIS), ArchUnit, JaCoCo com mínimo de 80% |
| Banco de teste | H2 em modo MySQL | sai; testes com Postgres real |
| Migrations | Flyway (vazia) | Flyway com `flyway-database-postgresql` |

Efeitos do Spring Boot 4 a tratar: Hibernate 7, Jackson 3, Jakarta EE 11 e a nova
organização dos starters. Os módulos `domain`, `application` e `infrastructure` continuam.
O domínio deixa de importar Spring (P18): a política de reconciliação passa a ser criada no
composition root.

Porta local do Postgres do all-zip: **5433** (decidido; a 5432 é do ecitizen). Registrar em
`ecitizen/docs/plataforma.md`.

**Aceite:** `./mvnw verify` verde, ArchUnit impedindo framework no `domain`, API sobe no
perfil local apontando para o Postgres em container.

## 6. Etapa 1: base e contrato

### 6.1 Modelo de dados (PostgreSQL)

| Tabela | Colunas principais | Origem |
|--------|--------------------|--------|
| `state` | `id`, `ibge_code char(2)`, `initials char(2)`, `name` | carga atual + código IBGE |
| `city` | `id`, `ibge_code char(7)`, `state_id`, `name`, `slug` | carga atual + código IBGE |
| `district` | `id`, `city_id`, `name`, `slug` | carga atual |
| `zip_code` | `id`, `code char(8)`, `street`, `street_source`, `district_id`, `city_id`, `location geography(Point,4326)`, `location_source`, `updated_at` | atual `address_searchs`, corrigida |
| `address_number` | `id`, `cnefe_id`, `zip_code char(8)`, `city_id`, `street_type`, `street_title`, `street_name`, `street_full`, `number integer`, `number_modifier`, `location geography(Point,4326)`, `geo_level smallint` | CNEFE (etapa 3) |
| `address_point` | `id`, `zip_code_id`, `number`, `complement`, `reference_note`, `location`, `source_system`, `created_at`, `updated_at` | atual `address_points`, alimentada pelos sistemas |

- CEP guardado só com dígitos; a API aceita com ou sem hífen e devolve com hífen.
- Índices GiST em todas as colunas `location`; índice por `(zip_code, number)` em
  `address_number`; índice trigram (`pg_trgm`) em `zip_code.street` e
  `address_number.street_full` para busca parcial.
- `street_source` e `location_source` dizem de onde veio cada dado (`LEGACY_SEED`,
  `CNEFE`, `VIACEP`, `MANUAL`), para auditoria da correção.
- Os ids inteiros atuais de cidade e bairro são mantidos na migração, para não quebrar
  quem já guardou referência.

### 6.2 Correção dos logradouros (P1)

Sem o arquivo original, a correção usa o prefixo que sobrou como chave:

1. Para cada CEP da base, buscar no CNEFE os endereços com o mesmo CEP.
2. Normalizar os nomes do CNEFE (sem acento, minúsculo) e escolher o mais frequente cujo
   início coincide com o texto truncado. Ex.: `'Rua Felipe Ant'` + CEP `06010-010` → o nome
   completo que o CNEFE tiver para esse CEP.
3. Gravar o nome do CNEFE e `street_source = 'CNEFE'`.
4. CEP sem endereço no CNEFE (CEP de grande usuário, caixa postal, CEP novo): consultar o
   ViaCEP em lote controlado, com intervalo entre chamadas, e gravar
   `street_source = 'VIACEP'`.
5. O que sobrar fica com o texto atual e `street_source = 'LEGACY_SEED'`, listado num
   relatório da carga.

Logradouros sem acento no nome original não foram cortados e não precisam de troca, mas
passam pela mesma conferência.

O CNEFE também publica uma planilha agregada por CEP; ela pode substituir as coordenadas
atuais por CEP (P2) com a mesma origem dos pontos por número.

### 6.3 Contrato v1

Todas as rotas sob `/api/v1`. Erros num corpo único (`application/problem+json`).

| Método e rota | Faz |
|---------------|-----|
| `GET /api/v1/zip-codes/{cep}` | endereço do CEP; 404 se não existir |
| `GET /api/v1/streets?q=&cityId=&page=&size=` | busca parcial de logradouro, paginada |
| `GET /api/v1/states`, `GET /api/v1/states/{id}` | estados, com `ibgeCode` |
| `GET /api/v1/cities?stateId=&q=&page=&size=`, `GET /api/v1/cities/{id}` | cidades, paginadas |
| `POST /api/v1/zip-codes/{cep}/reconcile` | reconciliação com o ViaCEP, separada da consulta (P6) |

Resposta de CEP:

```json
{
  "zipCode": "06010-010",
  "street": "<nome completo do logradouro>",
  "district": { "id": 39452, "name": "Centro" },
  "city": { "id": 9924, "ibgeCode": "3534401", "name": "Osasco" },
  "state": { "id": 26, "ibgeCode": "35", "initials": "SP" },
  "location": { "latitude": -23.5298563, "longitude": -46.7751999, "precision": "ZIP_CODE" }
}
```

`location` é `null` quando não houver coordenada. Os valores de `precision` estão na
seção 7.2. As rotas antigas saem; o ecitizen ainda não as usa.

**Aceite:** nenhum logradouro com `street_source = 'LEGACY_SEED'` em Osasco e Barueri;
CEP inexistente devolve 404; consulta não grava nada.

## 7. Etapa 2 e 3: buscas, CNEFE e geocodificação

### 7.1 Importação do CNEFE

- Fonte: arquivos CSV do CNEFE 2022 por UF e por município (5.570 municipais e 27 por UF),
  106,8 milhões de endereços no Brasil, cada um com latitude e longitude.
- Campos usados: `cod_unico_endereco`, `cod_municipio`, `cep`, `nom_tipo_seglogr`,
  `nom_titulo_seglogr`, `nom_seglogr`, `num_endereco`, `dsc_modificador`, `latitude`,
  `longitude`, `nv_geo_coord`.
- `nv_geo_coord` vira `geo_level`: 1 coordenada original do Censo, 2 modificada
  (apartamentos no mesmo número), 3 estimada, 4 face de quadra, 5 localidade, 6 setor
  censitário.
- Endereços sem número (cerca de 22,8% no Brasil) entram com `number` nulo e servem à
  interpolação por rua e à reversa.
- Carga: download do CSV → `COPY` numa tabela de staging → transformação para
  `address_number` → descarte da staging. Um comando idempotente por UF ou município
  (proposta: `./mvnw -pl infrastructure spring-boot:run -Dspring-boot.run.arguments=--import-cnefe=SP`
  ou um job separado; definir na implementação).
- Os dados ficam fora do Git (não usar LFS para o CNEFE); a carga baixa do IBGE.
- Citar a fonte (IBGE, CNEFE 2022) no README e na documentação da API.

### 7.2 Geocodificação por número

`GET /api/v1/geocode?zipCode=06010-010&number=120` (ou `street=&cityId=&number=`).

Ordem de busca, a resposta informa qual foi usada em `precision`:

| `precision` | Como |
|-------------|------|
| `ADDRESS` | ponto do CNEFE com o mesmo CEP e número (`geo_level` 1 a 3) |
| `INTERPOLATED` | estimativa entre os dois números mais próximos da mesma rua e lado (par ou ímpar) |
| `STREET` | ponto médio dos endereços da rua no CEP |
| `ZIP_CODE` | coordenada do CEP |
| `MANUAL` | ponto confirmado por um sistema em `address_point` (tem prioridade quando existe para o mesmo número e complemento) |

### 7.3 Reversa e proximidade

- `GET /api/v1/reverse?lat=&lon=`: endereço mais próximo (`ORDER BY location <-> :point
  LIMIT 1`), com a distância em metros. Usado quando o atendente marca o local no mapa.
- `GET /api/v1/addresses/nearby?lat=&lon=&radius=`: endereços num raio, paginados.
- `POST /api/v1/address-points`: grava o ponto confirmado por um sistema e devolve o id;
  `GET /api/v1/address-points?zipCode=&number=` lê (P9). Cobre imóveis posteriores a 2022.

**Aceite:** em Osasco, um número existente no CNEFE volta com `precision = ADDRESS`; um
número inexistente entre dois existentes volta `INTERPOLATED`; a reversa de um ponto do
CNEFE devolve o mesmo endereço.

## 8. Etapa 4: execução e implantação

Status: implementada (perfis `local`, `test`, `production`; `compose.yaml` com Postgres e API; `Dockerfile`; `/actuator/health`). A implantação em servidor fica para quando A2 for decidido.

- Schema inteiro em migrations Flyway em `db/migration` (P10). Dados de referência
  pequenos (estados, cidades, bairros) em migration ou carga; CEPs e CNEFE por comando de
  carga.
- Porta padrão da API fora das usadas pela plataforma: **8084** (decidido), registrada em
  `ecitizen/docs/plataforma.md` (P11).
- `Main` sem `System.setProperty`; perfil por `SPRING_PROFILES_ACTIVE` (P12).
- Perfis `local`, `test` e `production`, com o nome corrigido (P13).
- Credenciais só por variável de ambiente, `.env.example` no repositório (P14).
- `compose.yaml` com Postgres/PostGIS e a API; README com subida, carga e portas (P15).
- Health check (`/actuator/health`) para os outros sistemas.

## 9. Etapa 5: autenticação

Status: implementada em 08/12/2026, junto com o PR do kerberos que cadastra o all-zip (ADR 0005 do
kerberos).

- Cada sistema consumidor tem uma conta de serviço `<sistema>-svc` no realm `plataforma` do
  kerberos e obtém token por client credentials. O primeiro é o `ecitizen-svc`.
- O all-zip valida o JWT como resource server: issuer do realm `plataforma`, audience
  `all-zip-api`, assinatura pelas chaves públicas do Keycloak.
- Roles do client `all-zip-api`: `read` (todas as consultas) e `write` (`address-points` e
  `reconcile`). Sem token: 401; sem a role: 403. Health e info abertos.
- Configuração por `ALL_ZIP_JWT_ISSUER`, `ALL_ZIP_JWK_SET_URI` e `ALL_ZIP_JWT_AUDIENCE`.

## 10. Testes

- Domínio: CEP, normalização de logradouro, escolha do nome na correção (6.2),
  interpolação de número.
- Aplicação: casos de uso com fakes das portas.
- Persistência e consultas espaciais: Testcontainers com PostGIS e uma amostra pequena do
  CNEFE (alguns quarteirões de Osasco) em `src/test/resources`.
- Adapter do ViaCEP: `MockRestServiceServer`.
- ArchUnit: `domain` sem Spring, Jakarta, Hibernate e Jackson.

## 11. Pontos em aberto

| # | Pergunta | Proposta |
|---|----------|----------|
| A1 | Carga inicial: só SP ou o Brasil inteiro? | SP primeiro (Osasco e Barueri são os tenants de teste); Brasil quando o all-shop precisar |
| A2 | Onde o all-zip roda em produção e com quanto disco? O Brasil inteiro passa de 100 milhões de linhas | Definir junto com a produção do kerberos (AWS Lightsail) |
| A3 | Portas locais | **Decidido** em 08/12/2026: Postgres 5433, API 8084 |
| A4 | Como atualizar a base quando sair um CNEFE novo ou quando o ViaCEP divergir? | Reimportar por UF com o mesmo comando idempotente |
| A5 | Quem pode gravar `address_point` e como evitar ponto errado? | **Implementado**: só contas de serviço com a role `write`; `source_system` guardado |
| A6 | Realm das contas de serviço (etapa 5) | **Decidido**: realm `plataforma` (ADR 0005 do kerberos) |

## 12. Ordem

0 stack → 1 base e contrato → 2 buscas → 3 CNEFE e geocodificação → 4 execução e
implantação → 5 autenticação. Cada etapa é um PR próprio, com testes. A etapa 0 vem
primeiro porque a troca de banco muda a carga, as migrations e o índice espacial.

## Fontes

- IBGE, coordenadas dos endereços do Censo 2022: https://censo2022.ibge.gov.br/en/news-by-state/39074-for-the-first-time-ever-ibge-releases-geographic-coordinates-of-addresses-in-brazil
- Metadados do CNEFE 2022: https://metadadosgeo.ibge.gov.br/geonetwork_ibge/srv/api/records/517d0180-659e-41d8-81d3-b10d44de9b11
- Campos e níveis de geocodificação (camada CNEFE 2022 publicada pela Prefeitura do Rio): https://pgeo3.rio.rj.gov.br/arcgis/rest/services/Censo/CNEFE_2022/MapServer/0?f=pjson
- 106,8 milhões de endereços, 22,8% sem número, formato CSV: https://agenciagov.ebc.com.br/noticias/202406/censo-2022-brasil-tem-106-8-milhoes-de-enderecos-e-22-8-deles-nao-tem-numero
- Spring Boot 4.0, remoção do Undertow: https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Release-Notes
