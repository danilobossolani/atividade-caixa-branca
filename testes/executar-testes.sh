#!/usr/bin/env bash
# Compila e executa os testes do código original e do revisado.
# Uso (na raiz do repositório):  ./testes/executar-testes.sh
# Requisito: JDK 17 ou superior. As bibliotecas (JUnit 5 e H2) estão em lib/.
set -u
cd "$(dirname "$0")/.."

JUNIT=lib/junit-platform-console-standalone-1.9.1.jar
H2=lib/h2-2.2.220.jar
CP_COMPILAR="$JUNIT:$H2"

rm -rf build && mkdir -p build/original build/revisado evidencias

echo "== Compilando original"
javac --release 17 -encoding UTF-8 -cp "$CP_COMPILAR" -d build/original \
  original/AutenticacaoLegada.java testes/comum/*.java testes/original/*.java || exit 1

echo "== Compilando revisado"
javac --release 17 -encoding UTF-8 -Xlint:all,-path -cp "$CP_COMPILAR" -d build/revisado \
  revisado/src/autenticacao/*.java testes/comum/*.java testes/revisado/*.java || exit 1

echo "== Testes do ORIGINAL (falhas esperadas: demonstram os defeitos)"
java -Dstdout.encoding=UTF-8 -jar "$JUNIT" execute --include-engine=junit-jupiter -cp "build/original:$H2" \
  --select-class TesteAutenticacaoLegada --details=tree --disable-banner --disable-ansi-colors \
  | tee evidencias/saida-testes-original.txt

echo "== Testes do REVISADO"
java -Dstdout.encoding=UTF-8 -jar "$JUNIT" execute --include-engine=junit-jupiter -cp "build/revisado:$H2" \
  --select-class TesteAutenticacao --details=tree --disable-banner --disable-ansi-colors \
  | tee evidencias/saida-testes-revisado.txt
