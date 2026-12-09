# 운영 런북 — Oracle VM(또는 집 PC)

구성·이유는 `docs/server/deploy.md`. 여기는 **명령 순서**만. VM은 Ubuntu 24.04(ARM), 사용자 `ubuntu`, 저장소 폴더 `~/augment-lab-app` 기준.

| 파일 | 하는 일 |
|---|---|
| `compose.prod.yml` | Caddy(80·443, HTTPS 자동) + api(GHCR 이미지) + postgres(바깥 포트 없음) |
| `Caddyfile` | `API_HOST` → api, 보안 헤더, Search Console 확인 파일 |
| `.env.example` | `.env`에 채울 값 목록(비밀값은 VM에만) |
| `deploy.sh <sha>` | 받기 → 마이그레이션 → 교체 → 30초 건강 확인 → 실패면 이전 태그 |
| `backup.sh` / `restore.sh` | 암호화 백업 → Object Storage / 새 DB에 복원 |

## 1. 처음 한 번 (VM 설정)

```bash
# Docker
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu && exit            # 다시 SSH 접속해야 그룹이 먹는다

# 방화벽 — Oracle 콘솔 "보안 목록"에서 80·443 인그레스를 연 뒤, VM 안에서도 연다(Ubuntu 이미지 기본이 막혀 있다)
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
sudo netfilter-persistent save

# deploy/ 폴더만 받기
git clone --depth 1 --filter=blob:none --sparse https://github.com/dwhddnjs/augment-lab-app.git ~/augment-lab-app
cd ~/augment-lab-app && git sparse-checkout set deploy && cd deploy

# 값 채우기
cp .env.example .env && chmod 600 .env && nano .env

# DuckDNS 주소가 VM IP를 가리키게(5분마다, 토큰은 .env에서 읽는다)
( crontab -l 2>/dev/null; echo '*/5 * * * * . $HOME/augment-lab-app/deploy/.env && curl -fsS "https://www.duckdns.org/update?domains=${API_HOST%%.*}&token=$DUCKDNS_TOKEN&ip=" >/dev/null' ) | crontab -

# 첫 기동 — 태그는 GHCR의 최신 커밋 sha(CD가 올린 것). 이미지가 비공개면 먼저 docker login ghcr.io
./deploy.sh <커밋 sha>
docker compose -f compose.prod.yml up -d caddy     # 처음 한 번만(인증서 발급, 1분쯤)
curl -fsS https://$(. ./.env; echo $API_HOST)/healthz   # {"ok":true}
```

**CD 전용 SSH 키** — GitHub Actions가 `deploy.sh`만 실행하게 묶는다(`~/.ssh/authorized_keys`에 한 줄, 공개키는 S-09에서 만든 것):
```
command="/home/ubuntu/augment-lab-app/deploy/deploy.sh",no-port-forwarding,no-X11-forwarding,no-agent-forwarding,no-pty ssh-ed25519 AAAA… augmentlab-deploy
```
이 키로 접속하면 무슨 명령을 보내든 `deploy.sh`가 돌고, 보낸 글자(커밋 sha)는 `SSH_ORIGINAL_COMMAND`로 들어온다. sha 모양이 아니면 거부한다.

**Search Console 소유 확인**(구글 로그인 승인 도메인, `docs/server/setup-accounts.md` §4): 받은 `google….html`을 `deploy/site/`에 두면 Caddy가 `https://<API_HOST>/google….html`로 서빙한다. 커밋하지 않는다.

## 2. 배포·되돌리기

- 보통은 자동(CD: main 머지 → 이미지 → `deploy.sh <sha>`).
- **CD는 이미지 태그만 바꾼다** — `deploy/`의 compose·Caddyfile이 바뀐 커밋이 main에 들어가면 VM에서 `git -C ~/augment-lab-app pull --ff-only` 뒤 `API_TAG=$(cat .deployed-tag) docker compose -f compose.prod.yml up -d`.
- 손으로: `./deploy.sh <sha>`. 되돌리기도 같다: `./deploy.sh <이전 sha>` — 지금 태그는 `cat .deployed-tag`.
- **마이그레이션은 되돌리지 않는다.** 그래서 스키마 변경은 이전 이미지도 돌 수 있게 **추가만**(열·표 추가) 한다. 지우기는 그 코드가 다 빠진 다음 배포에서.
- 서버 재부팅 뒤엔 컨테이너가 스스로 다시 뜬다(`restart: unless-stopped`). 손으로 띄울 땐 `API_TAG=$(cat .deployed-tag) docker compose -f compose.prod.yml up -d`.

## 3. 로그·디스크

```bash
docker compose -f compose.prod.yml ps
API_TAG=$(cat .deployed-tag) docker compose -f compose.prod.yml logs --tail 200 api   # 오류만 남는다(이메일·토큰은 안 찍는다)
df -h / && docker system df                                                          # 로그는 컨테이너마다 10MB×3에서 돈다
```
모니터링: UptimeRobot(무료, 5분)에 `https://<API_HOST>/healthz` 등록 → 죽으면 메일.

## 4. 백업

1. Oracle 콘솔 → Object Storage → 버킷 `augmentlab-backup`(비공개) → **수명 주기 규칙** 2개: 접두어 `daily/` 7일 뒤 삭제, `weekly/` 28일 뒤 삭제.
   규칙을 걸기 전에 Identity → Policies에 정책 하나(없으면 `InsufficientServicePermissions`): `Allow service objectstorage-<리전> to manage object-family in tenancy where target.bucket.name='augmentlab-backup'`
2. 프로필 → **Customer Secret Keys** → 키 생성 → `.env`의 `BACKUP_S3_KEY_ID`·`BACKUP_S3_SECRET`. `BACKUP_S3_ENDPOINT`의 `NAMESPACE`는 테넌시 정보의 "Object Storage 네임스페이스".
3. `BACKUP_PASSPHRASE`를 정하고 **비밀번호 관리자에도** 적는다(잃으면 백업을 못 연다).
4. cron(매일 03:17 UTC = 12:17 KST):
   ```bash
   ( crontab -l; echo '17 3 * * * $HOME/augment-lab-app/deploy/backup.sh >> $HOME/backup.log 2>&1' ) | crontab -
   ./backup.sh && tail -1 ~/backup.log      # 지금 한 번
   ```
5. (선택) healthchecks.io 무료 체크를 만들어 `HEALTHCHECK_URL`에 — 하루 핑이 안 오면 메일.

**한 달에 한 번 맥으로 내려받기**(Oracle 계정 자체가 막히는 경우 대비) — VM에서 최신 파일을 받아 scp:
```bash
set -a; . ./.env; set +a
docker run --rm -v /tmp:/b -e AWS_ACCESS_KEY_ID="$BACKUP_S3_KEY_ID" -e AWS_SECRET_ACCESS_KEY="$BACKUP_S3_SECRET" -e AWS_DEFAULT_REGION="$BACKUP_S3_REGION" \
  amazon/aws-cli s3 cp "s3://$BACKUP_BUCKET/weekly/" /b/ --recursive --endpoint-url "$BACKUP_S3_ENDPOINT"
# 맥에서 — 지난달 사본을 지우고 받는다(개인정보처리방침: 맥 사본은 다음 달 사본으로 바꿀 때 삭제, 최대 약 2개월)
# rm -f ~/Backups/augmentlab-*.dump.gpg && scp ubuntu@<VM>:/tmp/augmentlab-*.dump.gpg ~/Backups/ && ssh ubuntu@<VM> 'rm -f /tmp/augmentlab-*.dump.gpg'
```

## 5. 복원 (리허설은 처음 한 번 꼭)

```bash
./restore.sh /tmp/augmentlab-20261210T031700Z.dump.gpg          # → 새 DB augmentlab_restore, 사용자·빌드 수 출력
```
운영 DB를 바꿔야 하는 사고일 때: api를 멈추고(`docker compose -f compose.prod.yml stop api`) → `psql`로 `ALTER DATABASE augmentlab RENAME TO augmentlab_broken; ALTER DATABASE augmentlab_restore RENAME TO augmentlab;` → `./deploy.sh $(cat .deployed-tag)`.
복원한 DB의 `build_rev`가 기기의 cursor보다 작으면 기기가 `reset`을 받아 알아서 다시 맞춘다(`spec/sync.md` §2-2).

## 6. 집 PC(Windows) 플랜 B — 다른 점만

- **WSL2 Ubuntu + systemd**(`/etc/wsl.conf`에 `[boot] systemd=true`)에 Docker Engine 설치 → 위 §1 그대로. Docker Desktop은 로그인해야 뜨므로 쓰지 않는다.
- Windows 작업 스케줄러로 부팅 때 `wsl -d Ubuntu --exec /bin/true`(로그인 없이 WSL 시작). BIOS "AC 전원 복구 시 켜짐", Windows Update "활성 시간" 설정.
- 공유기에서 80·443 → PC로 포트포워딩, WSL은 `netsh interface portproxy` 또는 WSL 미러 네트워킹(`networkingMode=mirrored`). DuckDNS는 집 공인 IP를 가리킨다(= **집 IP가 공개된다**).
- 백업 대상은 Oracle Object Storage 대신 아무 S3 호환(예: Cloudflare R2 무료 10GB)으로 `.env`의 `BACKUP_S3_*`만 바꾼다.
