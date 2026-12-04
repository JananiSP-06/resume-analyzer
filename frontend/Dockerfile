# ---- build stage ----
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# Leave empty to call the API on the same origin (/api, proxied by nginx).
# Set to a full URL (https://api.example.com/api) if the API lives elsewhere.
ARG REACT_APP_API_BASE_URL=""
ENV REACT_APP_API_BASE_URL=$REACT_APP_API_BASE_URL
ENV CI=false
RUN npm run build

# ---- runtime stage ----
FROM nginx:1.27-alpine
# nginx's entrypoint runs envsubst over /etc/nginx/templates/*.template at start-up.
ENV BACKEND_URL=http://backend:8080
COPY nginx.conf /etc/nginx/templates/default.conf.template
COPY --from=build /app/build /usr/share/nginx/html
EXPOSE 80
