#!/bin/sh
# Sobe banco, backend e painel. Na primeira vez demora alguns minutos (baixa imagens e compila).
docker compose up --build -d && echo "Pronto: abra http://localhost:5173"
