# Image Docker du MS7 Notification Service (Node.js)
# Construire l'image : docker build -t notification-service .
FROM node:20-alpine
WORKDIR /app
# Dependances d'abord (couche mise en cache tant que package.json ne change pas)
COPY package.json package-lock.json ./
RUN npm ci --omit=dev
COPY src ./src
COPY scripts ./scripts
EXPOSE 8087
ENTRYPOINT ["node", "src/server.js"]
