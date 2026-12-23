FROM node:22-alpine AS workspace
WORKDIR /srv/gitakosha
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
COPY apps/admin/package.json apps/admin/
COPY apps/web/package.json apps/web/
COPY packages/api-client/package.json packages/api-client/
COPY packages/theme/package.json packages/theme/
RUN corepack enable && pnpm install --frozen-lockfile
COPY apps/web apps/web
COPY packages packages
COPY contracts/openapi.yaml contracts/

FROM workspace AS development
EXPOSE 5173
CMD ["pnpm", "--filter", "web", "dev", "--host", "0.0.0.0", "--strictPort"]

FROM workspace AS build
ARG WEB_SITE_ORIGIN=http://localhost:5173
ARG VITE_SUPPORT_COFFEE_URL
ARG VITE_SUPPORT_DONATE_URL
ARG VITE_SUPPORT_SPONSOR_URL
COPY data/gita.json data/
RUN pnpm --filter web build

FROM nginx:alpine AS runtime
COPY apps/web/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /srv/gitakosha/apps/web/dist/ /usr/share/nginx/html/
