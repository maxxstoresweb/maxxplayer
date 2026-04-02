# Script para Limpar Cache do Gradle e Kotlin
# Execute este script para resolver problemas de cache

Write-Host "🧹 Limpando cache do Gradle e Kotlin..." -ForegroundColor Cyan
Write-Host ""

# Parar daemons do Gradle
Write-Host "1️⃣ Parando daemons do Gradle..." -ForegroundColor Yellow
./gradlew --stop
Write-Host "✅ Daemons parados" -ForegroundColor Green
Write-Host ""

# Limpar cache do Kotlin
Write-Host "2️⃣ Limpando cache do Kotlin..." -ForegroundColor Yellow
Remove-Item -Recurse -Force .gradle/kotlin -ErrorAction SilentlyContinue
Remove-Item -Recurse -Force app/build/tmp/kotlin-classes -ErrorAction SilentlyContinue
Write-Host "✅ Cache do Kotlin limpo" -ForegroundColor Green
Write-Host ""

# Limpar pasta build
Write-Host "3️⃣ Limpando pasta build..." -ForegroundColor Yellow
Remove-Item -Recurse -Force app/build -ErrorAction SilentlyContinue
Write-Host "✅ Pasta build limpa" -ForegroundColor Green
Write-Host ""

# Executar clean do Gradle
Write-Host "4️⃣ Executando Gradle clean..." -ForegroundColor Yellow
./gradlew clean --no-daemon
Write-Host "✅ Gradle clean concluído" -ForegroundColor Green
Write-Host ""

Write-Host "🎉 Cache limpo com sucesso!" -ForegroundColor Green
Write-Host ""
Write-Host "📦 Agora você pode compilar o projeto:" -ForegroundColor Cyan
Write-Host "   ./gradlew assembleDebug" -ForegroundColor White
Write-Host ""
