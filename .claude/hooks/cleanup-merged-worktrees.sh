#!/usr/bin/env bash
# SessionStart: PR이 머지된 워크트리(.claude/worktrees/*)를 지운다. DRY=1 이면 판단만 출력.
# 지우는 조건(전부 만족):
#   1. 그 브랜치의 PR이 MERGED이고, 로컬 HEAD == 머지된 PR의 마지막 커밋(머지 뒤 새 커밋이 있으면 남김)
#   2. 커밋 안 한 변경·추적 안 된 파일이 없다(빌드 캐시 같은 ignored 파일은 함께 지워진다)
#   3. 지금 세션이 그 폴더 안에서 돌고 있지 않다
set -uo pipefail
root=$(git -C "${CLAUDE_PROJECT_DIR:-$PWD}" rev-parse --path-format=absolute --git-common-dir 2>/dev/null) || exit 0
root=$(dirname "$root")
command -v gh >/dev/null || exit 0
here=$(pwd -P)
removed=()

for w in "$root"/.claude/worktrees/*/; do
  w=${w%/}
  [ -d "$w" ] || continue
  b=$(git -C "$w" branch --show-current 2>/dev/null) || continue
  [ -n "$b" ] || continue
  case "$here/" in "$(cd "$w" && pwd -P)/"*) continue ;; esac
  [ -z "$(git -C "$w" status --porcelain 2>/dev/null)" ] || continue
  merged=$(gh pr list --repo "$(git -C "$root" remote get-url origin)" --head "$b" --state merged --json headRefOid --jq '.[].headRefOid' 2>/dev/null) || continue
  head=$(git -C "$w" rev-parse HEAD)
  grep -qx "$head" <<<"$merged" || continue
  if [ "${DRY:-0}" = 1 ]; then echo "would remove: $w ($b)"; continue; fi
  git -C "$root" worktree remove "$w" 2>/dev/null && git -C "$root" branch -D "$b" >/dev/null 2>&1
  [ -d "$w" ] || removed+=("$(basename "$w")")
done
git -C "$root" worktree prune 2>/dev/null

if [ ${#removed[@]} -gt 0 ]; then
  printf '{"systemMessage":"머지된 워크트리 정리: %s"}\n' "${removed[*]}"
fi
