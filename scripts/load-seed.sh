#!/usr/bin/env bash
# Carrega estados, cidades, bairros e CEPs no PostgreSQL do all-zip.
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

DB_NAME="${DATABASE_NAME:-allzip}"
DB_USER="${DATABASE_USER:-allzip}"
PSQL=(docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -q -U "$DB_USER" -d "$DB_NAME")

if head -c 200 initdb/05-address_searchs.sql | grep -q "git-lfs.github.com"; then
  echo "initdb/05-address_searchs.sql ainda é um ponteiro do Git LFS. Rode: git lfs pull" >&2
  exit 1
fi

if ! "${PSQL[@]}" -tAc "SELECT to_regclass('public.states') IS NOT NULL" | grep -q t; then
  echo "Tabelas não encontradas. Suba a API uma vez para o Flyway criar o schema." >&2
  exit 1
fi

count=$("${PSQL[@]}" -tAc "SELECT count(*) FROM states")
if [ "$count" != "0" ]; then
  if [ "${1:-}" != "--force" ]; then
    echo "A base já tem dados ($count estados). Use --force para recarregar." >&2
    exit 1
  fi
  "${PSQL[@]}" -c "TRUNCATE address_points, address_searchs, districts, cities, states"
fi

convert() {
  sed -e '/^USE /d' -e '/^SET /d' -e '/^START TRANSACTION/d' -e '/^COMMIT/d' \
      -e 's/`//g' -e "s/\\\\'/''/g" "$1"
}

for file in 02-state.sql 03-cities.sql 04-districts.sql 05-address_searchs.sql; do
  echo "Carregando $file..."
  { echo "BEGIN;"; convert "initdb/$file"; echo "COMMIT;"; } | "${PSQL[@]}"
done

echo "Ajustando as sequências..."
for table in states cities districts address_searchs address_points; do
  "${PSQL[@]}" -c "SELECT setval(pg_get_serial_sequence('$table', 'id'), coalesce(max(id), 0) + 1, false) FROM $table"
done

"${PSQL[@]}" -c "SELECT (SELECT count(*) FROM states) AS states, (SELECT count(*) FROM cities) AS cities, (SELECT count(*) FROM districts) AS districts, (SELECT count(*) FROM address_searchs) AS zip_codes"
