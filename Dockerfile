FROM node:24-bookworm-slim AS ui
WORKDIR /ui
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build && test -s dist/index.html

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /backend
COPY backend/pom.xml ./
COPY backend/src/main/ src/main/
COPY --from=ui /ui/dist/ src/main/resources/static/
RUN mvn -B -ntp -DskipTests package && cp target/*.jar /app.jar

FROM amazoncorretto:17
WORKDIR /app
COPY --from=build /app.jar /app/frostlink.jar
ENV PORT=10000 SERVER_ADDRESS=0.0.0.0 FROSTLINK_DYNAMODB_ENABLED=false AWS_EC2_METADATA_DISABLED=true
ENV MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE=health LOGGING_LEVEL_COM_FROSTLINK=INFO
USER 10001:10001
EXPOSE 10000
CMD ["sh", "-c", "exec java -Xms64m -Xmx240m -XX:ActiveProcessorCount=2 -XX:+UseSerialGC -Dserver.port=$PORT -jar /app/frostlink.jar"]
