# Container for the Java backend (used by Render).
# The only external library is the MySQL JDBC driver in lib/.
# Set DB_URL, DB_USER and DB_PASSWORD on the host to connect to MySQL.
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY src ./src
COPY lib ./lib
RUN javac -cp "lib/*" -d out -sourcepath src src/plagiarism/server/*.java

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/out ./out
COPY --from=build /app/lib ./lib
COPY frontend ./frontend
COPY sample-docs ./sample-docs
# Render sets PORT; the server reads it and listens on 0.0.0.0
ENV PORT=8080
EXPOSE 8080
CMD ["java", "-cp", "out:lib/*", "plagiarism.server.PlagiarismServer"]
