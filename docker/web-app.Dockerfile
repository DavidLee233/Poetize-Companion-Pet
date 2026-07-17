FROM node:22-alpine AS build
WORKDIR /app
COPY web-app/package.json web-app/package-lock.json* ./
RUN npm install
COPY web-app/ .
RUN npm run build

FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
