@echo off
rem Сборка мода одним кликом (нужны JDK 17 и Gradle 8.6 в PATH, либо открой проект в IntelliJ IDEA)
gradle build
echo.
echo Готовый мод: build\libs\hollowbeta-2.0.0.jar
pause
