#!/usr/bin/env bash
# 백업 하나를 새 DB에 복원한다(리허설·사고 대응). 운영 DB(augmentlab)를 덮어쓰지 않는다.
# 사용: restore.sh <augmentlab-….dump.gpg 파일> [대상 DB 이름, 기본 augmentlab_restore]
set -euo pipefail
cd "$(dirname "$0")"
set -a; . ./.env; set +a

file="${1:?사용: restore.sh <백업 파일> [DB 이름]}"
db="${2:-augmentlab_restore}"
[[ "$db" =~ ^[a-z_][a-z0-9_]*$ && "$db" != augmentlab ]] || { echo "DB 이름이 이상하거나 운영 DB다: $db" >&2; exit 2; }
psql() { docker compose -f compose.prod.yml exec -T postgres psql -U postgres -v ON_ERROR_STOP=1 "$@"; }

psql -c "DROP DATABASE IF EXISTS $db" -c "CREATE DATABASE $db"
gpg --batch --decrypt --passphrase-file <(printf %s "$BACKUP_PASSPHRASE") "$file" |
  docker compose -f compose.prod.yml exec -T postgres pg_restore -U postgres --no-owner -d "$db"
psql -d "$db" -c "SELECT (SELECT count(*) FROM users) AS users, (SELECT count(*) FROM builds WHERE deleted_at IS NULL) AS builds"
echo "복원 끝: $db — 운영으로 바꾸려면 README §5"
