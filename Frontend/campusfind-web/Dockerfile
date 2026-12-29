# Image Docker du frontend Angular CampusFind
# Etape 1 : compilation Angular (Node)   -> dist/campusfind-web/browser
# Etape 2 : serveur web Nginx qui sert les pages et transmet /api a la Gateway
# Construire l'image : docker build -t campusfind-web .
FROM node:24-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npx ng build --configuration production

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/campusfind-web/browser /usr/share/nginx/html
EXPOSE 80
