@echo off
if not exist bin mkdir bin
echo Compilando...
javac -encoding UTF-8 -d bin src\*.java
if %errorlevel% neq 0 ( echo ERROR al compilar. & pause & exit /b 1 )
echo Listo. Ejecutando...
java -cp bin -Dfile.encoding=UTF-8 Main %*
