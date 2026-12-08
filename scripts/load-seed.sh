#!/usr/bin/env bash
# Carrega estados, cidades, bairros e CEPs no PostgreSQL do all-zip.
# Os CEPs passam pela tabela de carga legacy_address_searchs e vão para zip_codes.
#
# Os arquivos de initdb/ estão no formato do MariaDB. Este script converte cada um
# na hora (sem crases, sem USE, com \' trocado por '') e envia ao psql do container.
#
# Pré-requisitos:
#   1. git lfs pull   (initdb/05-address_searchs.sql está no Git LFS)
#   2. docker compose up -d postgres
#   3. a API ter subido uma vez, para o Flyway criar as tabelas
#
# Uso: scripts/load-seed.sh [--force]
#   --force apaga os dados atuais antes de carregar.
set -euo pipefail

cd "$(dirname "$0")/.."
if [ -f .env ]; then
  set -a
  . ./.env
  set +a
fi

DB_NAME="${POSTGRES_DB:-allzip}"
DB_USER="${POSTGRES_USER:-allzip}"
PSQL=(docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -q -U "$DB_USER" -d "$DB_NAME")

if head -c 200 initdb/05-address_searchs.sql | grep -q "git-lfs.github.com"; then
  echo "initdb/05-address_searchs.sql ainda é um ponteiro do Git LFS. Rode: git lfs pull" >&2
  exit 1
fi

if ! "${PSQL[@]}" -tAc "SELECT to_regclass('public.zip_codes') IS NOT NULL" | grep -q t; then
  echo "Tabelas não encontradas. Suba a API uma vez para o Flyway criar o schema." >&2
  exit 1
fi

count=$("${PSQL[@]}" -tAc "SELECT count(*) FROM states")
if [ "$count" != "0" ]; then
  if [ "${1:-}" != "--force" ]; then
    echo "A base já tem dados ($count estados). Use --force para recarregar." >&2
    exit 1
  fi
  "${PSQL[@]}" -c "TRUNCATE address_numbers, address_points, zip_codes, legacy_address_searchs, districts, cities, states"
fi

convert() {
  sed -e '/^USE /d' -e '/^SET /d' -e '/^START TRANSACTION/d' -e '/^COMMIT/d' \
      -e 's/`//g' -e "s/\\\\'/''/g" \
      -e 's/^INSERT INTO address_searchs /INSERT INTO legacy_address_searchs /' "$1"
}

for file in 02-state.sql 03-cities.sql 04-districts.sql 05-address_searchs.sql; do
  echo "Carregando $file..."
  { echo "BEGIN;"; convert "initdb/$file"; echo "COMMIT;"; } | "${PSQL[@]}"
done

echo "Levando os CEPs para zip_codes..."
"${PSQL[@]}" -c "SELECT set_state_ibge_codes(); SELECT import_legacy_zip_codes(); TRUNCATE legacy_address_searchs;"

echo "Ajustando as sequências..."
for table in states cities districts address_points; do
  "${PSQL[@]}" -c "SELECT setval(pg_get_serial_sequence('$table', 'id'), coalesce(max(id), 0) + 1, false) FROM $table"
done

"${PSQL[@]}" -c "SELECT (SELECT count(*) FROM states) AS states, (SELECT count(*) FROM cities) AS cities, (SELECT count(*) FROM districts) AS districts, (SELECT count(*) FROM zip_codes) AS zip_codes"
