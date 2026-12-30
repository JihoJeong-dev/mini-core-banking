# 자바 17이 들어 있는 이미지에서 시작
FROM eclipse-temurin:17-jre
# 앱을 둘 폴더
WORKDIR /app
# jar 넣기
COPY build/libs/mini-core-banking-0.0.1-SNAPSHOT.jar app.jar
# 앱 실행
ENTRYPOINT ["java","-jar", "app.jar"]

