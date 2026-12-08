# all-zip 🏢📍

O **all-zip** é um serviço back-end construído em **Java 21** projetado para gerenciar e fornecer informações detalhadas de geolocalização e endereços no Brasil. O serviço atua consultando, armazenando e reconciliando CEPs, logradouros, bairros, cidades e estados.

Além de contar com uma base de dados própria (relacional) alimentada nativamente via scripts de inicialização, a aplicação se integra com a API pública do **ViaCEP** atuando como mecanismo de consulta externa de resiliência e complemento.

## 🏗 Arquitetura

O projeto adota rigorosamente a **Arquitetura Hexagonal** (*Ports and Adapters*), isolando fortemente as regras de negócio de agentes e frameworks externos. Sua estrutura é separada em projetos independentes gerenciados via Maven (*multi-module*):

1. **`domain`**: O núcleo da aplicação. Contém regras de negócio puras, entidades (`Address`, `City`, `State`), e as definições das interfaces de saída (*Ports*). Não possui nenhuma dependência de infraestrutura/framework.
2. **`application`**: Casos de uso e orquestração dos serviços (ex: buscar CEP, reconciliar endereço, encontrar logradouro). Liga o que o sistema quer fazer com as regras de negócio.
3. **`infrastructure`**: Os adaptadores (*Adapters*) de entrada e saída, comunicando o domínio interno com o mundo externo através do Spring Boot (REST APIs), Banco de Dados (JPA/MariaDB) e chamadas API externas (ViaCEP).

## 🚀 Tecnologias Integradas

Mesma stack do ecitizen (plataforma de serviços compartilhados):
- **Linguagem**: Java 25 LTS
- **Framework**: Spring Boot 4.1 (Tomcat)
- **Banco de Dados**: PostgreSQL 18 com PostGIS (container `postgis/postgis:18-3.6`)
- **Persistência / Migrações**: Spring Data JPA e Flyway (`infrastructure/src/main/resources/db/migration`)
- **Integração Externa HTTP**: `RestClient` do Spring para o ViaCEP
- **Build**: Maven com wrapper (`./mvnw`)
- **Testes**: JUnit 5, Testcontainers (PostGIS real), ArchUnit e JaCoCo com cobertura mínima de 80%

## 📦 Principais Funcionalidades

- **Consultas Geográficas Básicas**: Listagem e buscas específicas de Estados e Cidades (`StateController` e `CityController`).
- **Motor Base de Busca e CEPs**:
  - Busca direta por código postal (`FindByZipCodeUseCase`).
  - Consulta reversa ou parcial de logradouros.
- **Integração e Fallback (ViaCEP)**: Integração com provedor público para recuperar e atualizar informações de CEPs não resolvidos localmente.
- **Reconciliação e Cadastros (Address Point)**: Políticas de conflito de logradouros para validar dados recebidos versus a base de dados interna, e registro de novos pontos de referência.

## 🐳 Como rodar localmente

Pré-requisitos: JDK 25, Docker e Git LFS.

```bash
cp .env.example .env              # ajuste a senha do banco
git lfs pull                      # baixa a carga de CEPs (86 MB)
docker compose up -d postgres     # PostgreSQL + PostGIS na porta 5433
./mvnw install -DskipTests          # instala os módulos
./mvnw -pl infrastructure spring-boot:run   # API na porta 8084; o Flyway cria as tabelas
scripts/load-seed.sh              # carrega estados, cidades, bairros e CEPs (rodar uma vez)
```

Portas: API **8084** e PostgreSQL **5433**, escolhidas para não conflitar com o kerberos
(8080 a 8082) e com o ecitizen (8083 e 5432).

```bash
./mvnw verify    # build, testes (precisa do Docker) e cobertura
```

A evolução planejada do serviço está em `docs/specs/SPEC — Evolução do all-zip para a plataforma.md`.
