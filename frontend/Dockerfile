FROM node:22-alpine AS build
WORKDIR /app
ARG VITE_BOT_URL=https://t.me/TutAndTamBot
ENV VITE_BOT_URL=$VITE_BOT_URL
COPY package.json package-lock.json* ./
RUN npm install --no-audit --no-fund
COPY . .
RUN npm run build

FROM nginx:1.27-alpine
RUN mkdir -p /app/logs
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=15s --timeout=5s --retries=5 \
  CMD wget -q -O /dev/null http://127.0.0.1/ || exit 1
