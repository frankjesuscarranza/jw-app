# Compila jw-api (Nuxt 4) y deja solo el servidor ya empaquetado.
# El contexto es esta carpeta: src/ es el clon de github.com/mtdvlpr-org/jw-api
# y extra/ son las rutas propias, que se copian encima sin tocar el clon.
FROM node:24-slim AS build
ENV CI=true
WORKDIR /app
RUN npm install -g pnpm@10.33.0
COPY src/ .
RUN pnpm install --frozen-lockfile
COPY extra/ .
RUN pnpm build

FROM node:24-slim
ENV NODE_ENV=production HOST=0.0.0.0 PORT=3000
WORKDIR /app
COPY --from=build /app/.output ./.output
# El registro usa pino-pretty, que se carga por nombre y Nuxt no lo incluye en .output.
RUN npm install --no-save --no-audit --no-fund pino-pretty@13.1.3
RUN mkdir -p .data && chown -R node:node /app
USER node
EXPOSE 3000
CMD ["node", ".output/server/index.mjs"]
