@echo off
echo ==========================================
echo       E-Commerce System Launcher
echo ==========================================

echo [1/2] Compiling source code...
javac -cp ".;mysql-connector-j-8.0.33.jar" *.java

if %errorlevel% neq 0 (
    echo.
    echo [ERROR] Compilation failed! Please check the errors above.
    pause
    exit /b %errorlevel%
)

echo [2/2] Starting application...
echo.
java -cp ".;mysql-connector-j-8.0.33.jar" MainApp

pause
