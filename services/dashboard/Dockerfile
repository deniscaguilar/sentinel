# syntax=docker/dockerfile:1

# Deps: só package*.json primeiro para cachear a instalação numa camada separada
# (só invalida se as dependências mudarem, não a cada alteração de código).
FROM node:24-alpine AS deps
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci

# Build: gera .next/standalone (server.js autocontido, sem precisar de
# node_modules completo no runtime — ver next.config.ts, output: "standalone").
FROM node:24-alpine AS build
WORKDIR /build
COPY --from=deps /build/node_modules ./node_modules
COPY . .
RUN npm run build

# Runtime: só o output standalone + assets estáticos, sem código-fonte/devDependencies.
FROM node:24-alpine AS runtime
RUN addgroup -S sentinel && adduser -S sentinel -G sentinel
WORKDIR /app
COPY --from=build /build/.next/standalone ./
COPY --from=build /build/.next/static ./.next/static
COPY --from=build /build/public ./public
RUN chown -R sentinel:sentinel /app
USER sentinel

EXPOSE 8080
ENV PORT=8080
ENV HOSTNAME=0.0.0.0
ENV NODE_ENV=production

HEALTHCHECK --interval=30s --timeout=5s --start-period=15s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/api/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["node", "server.js"]
