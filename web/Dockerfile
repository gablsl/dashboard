# Stage 1: install and build
FROM node:26.15.1-trixie-slim AS build
WORKDIR /build
ENV NEXT_TELEMETRY_DISABLED=1

COPY package.json package-lock.json ./
# "ci" installs exactly what the lock file says
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund

COPY . .
RUN npm run build

# Stage 2: only the small server that Next.js created (output: "standalone")
FROM node:26.15.1-trixie-slim
WORKDIR /app

ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 HOSTNAME=0.0.0.0 PORT=3000

# Files belong to root and the process runs as "node", so it cannot change its own code
COPY --from=build /build/.next/standalone ./
COPY --from=build /build/.next/static ./.next/static

USER node
EXPOSE 3000

# Checks only the web. If the API is down, the page must still open and say so.
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --start-interval=1s --retries=3 \
	CMD ["node", "-e", "fetch('http://127.0.0.1:3000/').then(r => process.exit(r.ok ? 0 : 1), () => process.exit(1))"]

CMD ["node", "server.js"]
