# syntax=docker/dockerfile:1.7
# =====================================================================
# NearJobs frontend - multi-stage Dockerfile
# Stage 1: build (Node 20)  -> Vite production bundle
# Stage 2: serve (Nginx)    -> static SPA + reverse proxy to backend
# =====================================================================

ARG NODE_IMAGE=node:20-alpine
ARG NGINX_IMAGE=nginxinc/nginx-unprivileged:1.27-alpine

# ---------- Build stage ----------
FROM ${NODE_IMAGE} AS build
WORKDIR /workspace

COPY package.json package-lock.json* ./
RUN --mount=type=cache,target=/root/.npm \
    if [ -f package-lock.json ]; then npm ci; else npm install; fi

COPY . .
ARG VITE_API_BASE_URL=/api/v1
ARG VITE_WS_BASE_URL=/ws
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL} \
    VITE_WS_BASE_URL=${VITE_WS_BASE_URL}
RUN npm run build

# ---------- Serve stage ----------
FROM ${NGINX_IMAGE} AS runtime
COPY --from=build /workspace/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
    CMD wget -qO- http://localhost:8080/healthz || exit 1
