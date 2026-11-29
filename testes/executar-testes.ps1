# Compila e executa os testes do código original e do revisado (Windows / PowerShell).
# Uso (na raiz do repositório):  powershell -ExecutionPolicy Bypass -File testes\executar-testes.ps1
# Requisito: JDK 17 ou superior. As bibliotecas (JUnit 5 e H2) estão em lib\.
Set-Location (Join-Path $PSScriptRoot "..")
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$JUNIT = "lib\junit-platform-console-standalone-1.9.1.jar"
$H2 = "lib\h2-2.2.220.jar"
$CP_COMPILAR = "$JUNIT;$H2"

Remove-Item -Recurse -Force build -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force build\original, build\revisado, evidencias | Out-Null

Write-Host "== Compilando original"
javac --release 17 -encoding UTF-8 -cp $CP_COMPILAR -d build\original `
  original\AutenticacaoLegada.java (Get-ChildItem testes\comum\*.java).FullName (Get-ChildItem testes\original\*.java).FullName
if ($LASTEXITCODE -ne 0) { exit 1 }

Write-Host "== Compilando revisado"
javac --release 17 -encoding UTF-8 -Xlint:all,-path -cp $CP_COMPILAR -d build\revisado `
  (Get-ChildItem revisado\src\autenticacao\*.java).FullName (Get-ChildItem testes\comum\*.java).FullName (Get-ChildItem testes\revisado\*.java).FullName
if ($LASTEXITCODE -ne 0) { exit 1 }

Write-Host "== Testes do ORIGINAL (falhas esperadas: demonstram os defeitos)"
java "-Dstdout.encoding=UTF-8" -jar $JUNIT execute --include-engine=junit-jupiter -cp "build\original;$H2" `
  --select-class TesteAutenticacaoLegada --details=tree --disable-banner --disable-ansi-colors |
  Tee-Object -FilePath evidencias\saida-testes-original.txt

Write-Host "== Testes do REVISADO"
java "-Dstdout.encoding=UTF-8" -jar $JUNIT execute --include-engine=junit-jupiter -cp "build\revisado;$H2" `
  --select-class TesteAutenticacao --details=tree --disable-banner --disable-ansi-colors |
  Tee-Object -FilePath evidencias\saida-testes-revisado.txt
