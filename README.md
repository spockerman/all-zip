# all-zip 🏢📍

O **all-zip** é um serviço back-end construído em **Java 25** projetado para gerenciar e fornecer informações detalhadas de geolocalização e endereços no Brasil. O serviço atua consultando, armazenando e reconciliando CEPs, logradouros, bairros, cidades e estados.

Além de contar com uma base de dados própria (relacional) alimentada nativamente via scripts de inicialização, a aplicação se integra com a API pública do **ViaCEP** atuando como mecanismo de consulta externa de resiliência e complemento.

## 🏗 Arquitetura

O projeto adota rigorosamente a **Arquitetura Hexagonal** (*Ports and Adapters*), isolando fortemente as regras de negócio de agentes e frameworks externos. Sua estrutura é separada em projetos independentes gerenciados via Maven (*multi-module*):

1. **`domain`**: O núcleo da aplicação. Contém regras de negócio puras, modelos (`ZipCode`, `ZipCodeAddress`, `GeoPoint`, `City`, `State`), e as definições das interfaces de saída (*Ports*). Não possui nenhuma dependência de infraestrutura/framework.
2. **`application`**: Casos de uso e orquestração dos serviços (ex: buscar CEP, reconciliar endereço, encontrar logradouro). Liga o que o sistema quer fazer com as regras de negócio.
3. **`infrastructure`**: Os adaptadores (*Adapters*) de entrada e saída, comunicando o domínio interno com o mundo externo através do Spring Boot (REST APIs), Banco de Dados (JdbcClient/PostgreSQL + PostGIS) e chamadas API externas (ViaCEP).

## 🚀 Tecnologias Integradas

Mesma stack do ecitizen (plataforma de serviços compartilhados):
- **Linguagem**: Java 25 LTS
- **Framework**: Spring Boot 4.1 (Tomcat)
- **Banco de Dados**: PostgreSQL 18 com PostGIS (container `postgis/postgis:18-3.6`)
- **Persistência / Migrações**: `JdbcClient` (SQL explícito, sem JPA) e Flyway (`infrastructure/src/main/resources/db/migration`)
- **Integração Externa HTTP**: `RestClient` do Spring para o ViaCEP e a API de localidades do IBGE
- **Build**: Maven com wrapper (`./mvnw`)
- **Testes**: JUnit 5, Testcontainers (PostGIS real), ArchUnit e JaCoCo com cobertura mínima de 80%

## 📦 API (v1)

| Método e rota | O que faz |
|---|---|
| `GET /api/v1/zip-codes/{cep}` | Endereço do CEP (aceita `06010-030` ou `06010030`): logradouro, complemento, bairro, cidade com código IBGE, UF, DDD, coordenada e fontes. Só lê a base local. |
| `POST /api/v1/zip-codes/{cep}/reconcile` | Consulta o ViaCEP e atualiza o logradouro do CEP quando for o caso. |
| `GET /api/v1/states` | Estados, com código IBGE. |
| `GET /api/v1/cities?stateId=&q=&page=0&size=50` | Cidades paginadas; `q` ignora acentos e maiúsculas. `size` vai até 200. |
| `GET /api/v1/cities/{id}` | Uma cidade. |
| `GET /api/v1/streets?q=&cityId=&page=0&size=20` | Busca parcial de logradouro: todas as palavras precisam aparecer, sem diferenciar acentos e maiúsculas; os nomes mais parecidos vêm primeiro. Cada item é um CEP. |
| `GET /api/v1/geocode?zipCode=&number=` | Coordenada do imóvel. Ordem: ponto confirmado por um sistema (`MANUAL`), ponto do CNEFE com o mesmo CEP e número (`ADDRESS`), estimativa entre os números vizinhos do mesmo lado (`INTERPOLATED`), centro dos endereços do CEP (`STREET`) e coordenada do CEP (`ZIP_CODE`). A precisão vem em `location.precision`. |
| `GET /api/v1/reverse?lat=&lon=` | Endereço mais próximo do ponto (até 5 km), com `distanceMeters`: o imóvel do CNEFE se houver um a até 150 m (`ADDRESS`, com número), senão o CEP mais próximo (`ZIP_CODE`). |
| `GET /api/v1/addresses/nearby?lat=&lon=&radius=500&page=0&size=20` | CEPs num raio de até 5 km, do mais perto ao mais longe. |
| `POST /api/v1/address-points` | Grava o ponto de um imóvel confirmado por um sistema (`zipCode`, `number`, `complement`, `referenceNote`, `latitude`, `longitude`, `sourceSystem`) e devolve 201 com o id. Repetir CEP, número e complemento dá 409. |
| `GET /api/v1/address-points?zipCode=&number=` | Pontos gravados para o CEP (e número, se informado). |

### Autenticação

Toda rota `/api/v1` exige um token do **kerberos** (Keycloak central), emitido para uma conta de
serviço do sistema que chama (client credentials, realm `plataforma`, ADR 0005 do kerberos).
O token precisa ter o audience `all-zip-api` e as roles do client `all-zip-api`:

| Role | Libera |
|---|---|
| `read` | todas as consultas (`GET`) |
| `write` | `POST /api/v1/address-points` e `POST /api/v1/zip-codes/{cep}/reconcile` |

Sem token: 401. Token sem a role: 403. `/actuator/health` e `/actuator/info` ficam abertos.

```bash
# Com o kerberos no ar (cd ../kerberos && docker compose up -d --build terraform mailpit),
# o segredo da conta ecitizen-svc (gerado pelo Keycloak) sai do Terraform do kerberos:
(cd ../kerberos && docker compose run --rm terraform "terraform output -raw ecitizen_all_zip_env")
# Com ALL_ZIP_CLIENT_SECRET daquela saída:
TOKEN=$(curl -s -d grant_type=client_credentials -d client_id=ecitizen-svc \
  -d client_secret="$ALL_ZIP_CLIENT_SECRET" \
  http://localhost:8080/realms/plataforma/protocol/openid-connect/token | jq -r .access_token)
curl -H "Authorization: Bearer $TOKEN" 'localhost:8084/api/v1/geocode?zipCode=06010010&number=100'
```

Para outro sistema chamar o all-zip, acrescente-o em `consumers` no
`infra/terraform/envs/local/all-zip.tf` do kerberos.

Erros seguem o `application/problem+json` (RFC 9457): 400 para CEP ou parâmetro inválido,
404 para CEP ou cidade inexistente ou nenhum CEP perto do ponto, 409 para conflito de dados e 502 quando o ViaCEP não responde.

As coordenadas por imóvel vêm do **IBGE, Cadastro Nacional de Endereços para Fins Estatísticos
(CNEFE), Censo 2022**, carregado pelo importador abaixo. Sem a carga do CNEFE, `geocode` e `reverse`
caem para a coordenada do CEP. A busca por proximidade (`addresses/nearby`) ainda lista CEPs.

## 🐳 Como rodar localmente

Pré-requisitos: JDK 25, Docker e Git LFS.

```bash
cp .env.example .env              # ajuste a senha do banco
git lfs pull                      # baixa a carga de CEPs (86 MB)
docker compose up -d postgres     # PostgreSQL + PostGIS na porta 5433
./mvnw install -DskipTests          # instala os módulos
SPRING_PROFILES_ACTIVE=local ./mvnw -pl infrastructure spring-boot:run   # API na 8084; o Flyway cria as tabelas
scripts/load-seed.sh              # carrega estados, cidades, bairros e CEPs (rodar uma vez)
```

Ou tudo em containers (a imagem da API é construída a partir do código):

```bash
docker compose up -d --build      # PostgreSQL + API; a API espera o banco ficar pronto
scripts/load-seed.sh              # na primeira vez
curl localhost:8084/actuator/health
```

### Perfis

| Perfil | Uso |
|---|---|
| `local` | desenvolvimento: SQL no log, detalhes no health check |
| `test` | testes automatizados (ativado pelos próprios testes) |
| `production` | imagem Docker e servidores: porta por `SERVER_PORT` (padrão 8084), sem detalhes no health check |

O perfil vem de `SPRING_PROFILES_ACTIVE`; a imagem Docker usa `production`. Credenciais só por
variável de ambiente ou pelo `.env` (nunca no repositório): `POSTGRES_DB`, `POSTGRES_USER`,
`POSTGRES_PASSWORD`, `DATABASE_HOST`, `DATABASE_PORT` (ou `DATABASE_NAME`, `DATABASE_USER`,
`DATABASE_PASSWORD`).

### Health check

Para os outros sistemas e para o Docker: `GET /actuator/health` (geral, inclui o banco),
`/actuator/health/readiness` e `/actuator/health/liveness`. `GET /actuator/info` traz nome e fontes
de dados. Nenhum outro endpoint do actuator é exposto.

Portas: API **8084** e PostgreSQL **5433**, escolhidas para não conflitar com o kerberos
(8080 a 8082) e com o ecitizen (8083 e 5432).

```bash
./mvnw verify    # build, testes (precisa do Docker) e cobertura
```

## 🔧 Importações (rodam uma vez e encerram)

Corrigem a carga legada: códigos IBGE das cidades e nomes de logradouro cortados no primeiro acento.
Precisam de acesso à internet (IBGE e ViaCEP) e dos arquivos do CNEFE 2022 baixados do site do IBGE.

Com a imagem Docker, coloque os arquivos em `./data` (montada em `/data`, fora do Git):

```bash
docker compose run --rm api --spring.main.web-application-type=none \
  --all-zip.import.ibge-municipalities=true --all-zip.import.cnefe-files=/data/35_SP.zip
```

Ou pelo jar:

```bash
./mvnw -q install -DskipTests
JAR=infrastructure/target/infrastructure-1.0.0.jar
java -jar $JAR --spring.main.web-application-type=none \
  --all-zip.import.ibge-municipalities=true \
  --all-zip.import.cnefe-files=/dados/cnefe/35_SP.zip,/dados/cnefe/33_RJ.zip \
  --all-zip.import.viacep-limit=5000
```

- `ibge-municipalities`: preenche `cities.ibge_code` pela API de localidades do IBGE.
- `cnefe-files`: CSV ou ZIP do CNEFE (um por UF ou município). Completa os logradouros cortados
  (`street_source = CNEFE`) e carrega os endereços por número em `address_numbers` (COPY + upsert pelo
  código único do CNEFE; repetir atualiza). Em teste local, 300 mil endereços levaram cerca de 12 s.
  Para só corrigir os nomes, use `--all-zip.import.cnefe-addresses=false`.
  Use `--all-zip.import.cnefe-charset=ISO-8859-1` se o arquivo não estiver em UTF-8.
- `cnefe-zip-codes`: cria os CEPs que aparecem nos endereços do CNEFE mas não existem na base
  (logradouro e cidade mais frequentes, coordenada no centro dos endereços, DDD dos outros CEPs da
  cidade, sem bairro, porque o CNEFE não informa o bairro). Roda sozinho depois de carregar endereços do CNEFE;
  `=true` roda sem arquivos, com os endereços já carregados; `=false` desliga. Repetir não duplica.
  O CEP criado cuja faixa não bate com a UF da cidade (ex.: 31317-200, faixa de MG, ligado a Cabreúva/SP)
  não é descartado: a API devolve `"suspect": true` (vale para qualquer CEP da base). Faixas em `StateZipCodeRanges`.
- `viacep-limit`: quantos CEPs ainda com logradouro da carga consultar no ViaCEP (1 por segundo).

As três podem ser usadas juntas ou separadas, e repetir não estraga o que já foi corrigido.

Para só criar os CEPs a partir dos endereços já carregados:

```bash
docker compose run --rm api --spring.main.web-application-type=none --all-zip.import.cnefe-zip-codes=true
```

A evolução planejada do serviço está em `docs/specs/SPEC — Evolução do all-zip para a plataforma.md`.
