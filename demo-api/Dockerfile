FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY DemoApi.java .
RUN javac DemoApi.java
USER 1000
CMD ["java","DemoApi"]
