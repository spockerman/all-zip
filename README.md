# all-zip 🏢📍

O **all-zip** é um serviço back-end construído em **Java 21** projetado para gerenciar e fornecer informações detalhadas de geolocalização e endereços no Brasil. O serviço atua consultando, armazenando e reconciliando CEPs, logradouros, bairros, cidades e estados.

Além de contar com uma base de dados própria (relacional) alimentada nativamente via scripts de inicialização, a aplicação se integra com a API pública do **ViaCEP** atuando como mecanismo de consulta externa de resiliência e complemento.

## 🏗 Arquitetura

O projeto adota rigorosamente a **Arquitetura Hexagonal** (*Ports and Adapters*), isolando fortemente as regras de negócio de agentes e frameworks externos. Sua estrutura é separada em projetos independentes gerenciados via Maven (*multi-module*):

1. **`domain`**: O núcleo da aplicação. Contém regras de negócio puras, entidades (`Address`, `City`, `State`), e as definições das interfaces de saída (*Ports*). Não possui nenhuma dependência de infraestrutura/framework.
2. **`application`**: Casos de uso e orquestração dos serviços (ex: buscar CEP, reconciliar endereço, encontrar logradouro). Liga o que o sistema quer fazer com as regras de negócio.
3. **`infrastructure`**: Os adaptadores (*Adapters*) de entrada e saída, comunicando o domínio interno com o mundo externo através do Spring Boot (REST APIs), Banco de Dados (JPA/MariaDB) e chamadas API externas (ViaCEP).

## 🚀 Tecnologias Integradas

A stack de tecnologia adotada é composta por padrão de mercado atual:
- **Linguagem**: Java 21
- **Gerenciador de Build**: Maven
- **Framework Principal**: Spring Boot 3.2 (embutido com servidor **Undertow**)
- **Banco de Dados**: MariaDB 11.4 (Containerizado via Docker)
- **Persistência / Migrações**: Spring Data JPA & Flyway
- **Integração Externa HTTP**: Spring WebFlux (utilizado estritamente para requisições reativas ao integrador externo)

## 📦 Principais Funcionalidades

- **Consultas Geográficas Básicas**: Listagem e buscas específicas de Estados e Cidades (`StateController` e `CityController`).
- **Motor Base de Busca e CEPs**:
  - Busca direta por código postal (`FindByZipCodeUseCase`).
  - Consulta reversa ou parcial de logradouros.
- **Integração e Fallback (ViaCEP)**: Integração com provedor público para recuperar e atualizar informações de CEPs não resolvidos localmente.
- **Reconciliação e Cadastros (Address Point)**: Políticas de conflito de logradouros para validar dados recebidos versus a base de dados interna, e registro de novos pontos de referência.

## 🐳 Como rodar a Infraestrutura Local

O projeto conta com um ambiente `docker-compose.yml` simples e pré-configurado contendo todo o script DDL e os dados estáticos necessários (cidades e estados) para popular o MariaDB provido.

```bash
# Sobe o banco de dados MariaDB com os scripts executando a porta 3308
docker-compose up -d
```
