#!/usr/bin/env bash
# 매일 VM cron(README §4): pg_dump(압축 형식) → gpg 대칭 암호화 → Oracle Object Storage(S3 호환).
# daily/·weekly/(일요일) 접두어로 올리고, 보관 기간(7일·28일)은 버킷의 수명 주기 규칙이 지운다.
set -euo pipefail
cd "$(dirname "$0")"
set -a; . ./.env; set +a

kind=daily; [ "$(date -u +%u)" = 7 ] && kind=weekly
name="augmentlab-$(date -u +%Y%m%dT%H%M%SZ).dump.gpg"
out="$(mktemp -d)"; trap 'rm -rf "$out"' EXIT

docker compose -f compose.prod.yml exec -T postgres pg_dump -U postgres --format=custom augmentlab |
  gpg --batch --yes --symmetric --cipher-algo AES256 --passphrase-file <(printf %s "$BACKUP_PASSPHRASE") -o "$out/$name"

docker run --rm -v "$out:/b:ro" \
  -e AWS_ACCESS_KEY_ID="$BACKUP_S3_KEY_ID" -e AWS_SECRET_ACCESS_KEY="$BACKUP_S3_SECRET" -e AWS_DEFAULT_REGION="$BACKUP_S3_REGION" \
  amazon/aws-cli s3 cp "/b/$name" "s3://$BACKUP_BUCKET/$kind/$name" --endpoint-url "$BACKUP_S3_ENDPOINT" --only-show-errors

echo "$(date -u +%FT%TZ) 백업 $kind/$name $(du -h "$out/$name" | cut -f1)"
[ -z "${HEALTHCHECK_URL:-}" ] || curl -fsS -m 10 "$HEALTHCHECK_URL" >/dev/null
