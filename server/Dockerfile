# 서버 이미지 — CI가 arm64(Oracle VM)·amd64로 빌드한다. 마이그레이션은 같은 이미지로:
#   docker compose run --rm api npx prisma migrate deploy
FROM node:22-slim AS base
# Prisma 마이그레이션 엔진이 OpenSSL을 쓴다(slim 이미지엔 없다)
RUN apt-get update -y && apt-get install -y --no-install-recommends openssl && rm -rf /var/lib/apt/lists/*
WORKDIR /app

FROM base AS build
COPY package.json package-lock.json prisma.config.ts ./
COPY prisma ./prisma
RUN npm ci
COPY . .
RUN npm run build && npm prune --omit=dev --ignore-scripts

FROM base
ENV NODE_ENV=production PORT=3000
# prisma CLI는 dependencies(마이그레이션용) — dev 의존성은 build 단계에서 prune
COPY --from=build --chown=node:node /app/node_modules ./node_modules
COPY --from=build --chown=node:node /app/dist ./dist
COPY --from=build --chown=node:node /app/prisma ./prisma
COPY --from=build --chown=node:node /app/package.json /app/prisma.config.ts ./
USER node
EXPOSE 3000
CMD ["node", "dist/main.js"]
