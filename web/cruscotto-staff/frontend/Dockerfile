# Frontend ARCADE Milano (home, cruscotto staff, portale espositori).
# Fase 1: compila con Vite. Fase 2: serve i file statici con nginx.

FROM node:22-alpine AS build
WORKDIR /app

COPY package.json package-lock.json* ./
RUN if [ -f package-lock.json ]; then npm ci --no-audit --no-fund; else npm install --no-audit --no-fund; fi

COPY . .

# Le variabili VITE_* entrano nel codice al momento della compilazione (non sono segreti: finiscono nel browser).
ARG VITE_API_BASE_URL
ARG VITE_ID_EDIZIONE=2026
ARG VITE_PERMANENZA_MINUTI=120
ARG VITE_REFRESH_MS=60000
ARG VITE_URL_POWERBI=
ARG VITE_URL_BACKOFFICE=
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL \
    VITE_ID_EDIZIONE=$VITE_ID_EDIZIONE \
    VITE_PERMANENZA_MINUTI=$VITE_PERMANENZA_MINUTI \
    VITE_REFRESH_MS=$VITE_REFRESH_MS \
    VITE_URL_POWERBI=$VITE_URL_POWERBI \
    VITE_URL_BACKOFFICE=$VITE_URL_BACKOFFICE

RUN npm run build

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=30s --timeout=3s --retries=3 CMD wget -qO- http://127.0.0.1/ >/dev/null || exit 1