# CI и тесты: как запускать

1. **CircleCI** (`.circleci/config.yml`): задания `build` → `audit-suite` и `server-smoke`. Запуск: Trigger Pipeline на ветке `main` (автозапуск по push нужно включить в настройках проекта).
2. **Локально, сборка и тесты проекта:** `./gradlew build test`.
3. **Локально, аудит-набор:** `bash audit/run_audit.sh` (JDK 17+, curl). Результат: `build/audit/audit-result.txt`.
4. **Локально, сервер:** `bash tools/ci-server-smoke.sh` (создаёт `run/`, пишет `server-smoke.log`).
5. **Клиент:** `./gradlew runClient` вручную, в CI не запускается.

Состав `audit/`: `shim/` (мини-JUnit), `stubs/` и `stubs_mod/` (заглушки Minecraft/Forge), `tests/` (CoreAuditTests, RuntimeAuditTests, MiscRuntimeAuditTests, V1255Tests).
