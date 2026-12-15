@echo off
REM Sobe banco, backend e painel. Na primeira vez demora alguns minutos (baixa imagens e compila).
docker compose up --build -d
if %errorlevel% neq 0 exit /b %errorlevel%
echo Pronto: abrindo http://localhost:5173
start http://localhost:5173
