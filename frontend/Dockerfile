# =====================================================================
# Stage 1: Build da aplicação Angular com Node 22 Alpine
# =====================================================================
FROM node:22-alpine AS builder

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY . .
RUN npm run build

# =====================================================================
# Stage 2: Servidor Nginx para arquivos estáticos + proxy /api/
# =====================================================================
FROM nginx:alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist/frontend/browser /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
