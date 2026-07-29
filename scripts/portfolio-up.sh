#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

echo "==> Subindo MySQL + garage-sim"
docker compose up -d mysql garage-sim

echo "==> Aguardando MySQL"
for i in $(seq 1 40); do
  if docker compose exec -T mysql mysqladmin ping -h localhost -uroot -proot --silent 2>/dev/null; then
    break
  fi
  sleep 2
done

echo "==> Build JAR"
./gradlew bootJar -q

JAR="$(ls -1 build/libs/*-SNAPSHOT.jar 2>/dev/null | head -1 || ls -1 build/libs/*.jar | grep -v plain | head -1)"
echo "==> Subindo app ($JAR) na porta 3003"
if curl -fsS "http://localhost:3003/actuator/health" >/dev/null 2>&1; then
  echo "App já responde em :3003"
else
  nohup java -jar "$JAR" --server.port=3003 > /tmp/estapar-portfolio.log 2>&1 &
  echo $! > /tmp/estapar-portfolio.pid
fi

echo "==> Aguardando health"
for i in $(seq 1 60); do
  if curl -fsS "http://localhost:3003/actuator/health" >/dev/null 2>&1; then
    echo "OK http://localhost:3003/actuator/health"
    echo "Simulador: http://localhost:3000/garage"
    echo "Logs: /tmp/estapar-portfolio.log  PID: $(cat /tmp/estapar-portfolio.pid 2>/dev/null || echo n/a)"
    exit 0
  fi
  sleep 3
done

echo "Timeout. Ver /tmp/estapar-portfolio.log" >&2
tail -n 80 /tmp/estapar-portfolio.log >&2 || true
exit 1
