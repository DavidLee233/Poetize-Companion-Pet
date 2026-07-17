FROM node:22-alpine AS build
WORKDIR /app
COPY web-admin/package.json web-admin/package-lock.json* ./
RUN npm install
COPY web-admin/ .
RUN npm run build

FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
