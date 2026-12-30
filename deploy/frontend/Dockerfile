FROM node:24-bookworm-slim AS build
WORKDIR /build
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/index.html frontend/tsconfig*.json frontend/vite.config.ts ./
COPY frontend/public public
COPY frontend/src src
COPY frontend/test test
RUN npm run build

FROM nginx:1.30-alpine
COPY deploy/frontend/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist/ /srv/algosteady/
EXPOSE 8080
