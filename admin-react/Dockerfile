FROM node:20-alpine AS builder

WORKDIR /app

ARG VITE_ADMIN_BASE_PATH=/admin/
ENV VITE_ADMIN_BASE_PATH=$VITE_ADMIN_BASE_PATH

COPY package*.json ./
RUN npm ci

COPY . .
RUN npm run build

FROM alpine:3.20

WORKDIR /app

COPY --from=builder /app/dist /opt/dist

VOLUME ["/app/dist"]

CMD ["sh", "-c", "mkdir -p /app/dist; rm -rf /app/dist/* /app/dist/.[!.]* /app/dist/..?* 2>/dev/null || true; cp -a /opt/dist/. /app/dist/; chmod -R a+rX /app/dist; exec tail -f /dev/null"]
