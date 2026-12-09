#!/usr/bin/env bash
# 배포 한 번: 이미지 받기 → DB 마이그레이션 → api 교체 → /healthz 30초 확인 → 실패면 이전 태그로 되돌림.
# 사용: deploy.sh <커밋 sha>. CD는 SSH 강제 명령(authorized_keys command=)으로 이것만 실행한다 — 그때 인자는 SSH_ORIGINAL_COMMAND.
# 마이그레이션은 되돌리지 않는다 → 마이그레이션은 이전 이미지도 돌 수 있게(추가만) 만든다.
set -euo pipefail
cd "$(dirname "$0")"

tag="${1:-${SSH_ORIGINAL_COMMAND:-}}"
[[ "$tag" =~ ^[0-9a-f]{7,40}$ ]] || { echo "사용: deploy.sh <커밋 sha>" >&2; exit 2; }
prev="$(cat .deployed-tag 2>/dev/null || true)"
compose() { API_TAG="$1" docker compose -f compose.prod.yml "${@:2}"; }

healthy() {
  for _ in $(seq 30); do
    compose "$1" exec -T api node -e "fetch('http://localhost:3000/healthz').then(r=>process.exit(r.ok?0:1),()=>process.exit(1))" 2>/dev/null && return 0
    sleep 1
  done
  return 1
}

echo "배포 $tag (이전 ${prev:-없음})"
compose "$tag" pull api
compose "$tag" run --rm api npx prisma migrate deploy
compose "$tag" up -d api
if healthy "$tag"; then
  echo "$tag" > .deployed-tag
  docker image prune -af --filter "until=168h" >/dev/null || true
  echo "완료 $tag"
  exit 0
fi

echo "건강 확인 실패 — 되돌림" >&2
if [ -n "$prev" ]; then
  compose "$prev" up -d api
  healthy "$prev" && echo "이전 태그 $prev 로 되돌림" >&2
fi
exit 1
