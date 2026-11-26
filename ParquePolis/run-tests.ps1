# Compila o código e os testes e corre-os com a JUnit (sem Maven/Gradle).
# Uso:  .\run-tests.ps1                                   corre todos os testes
#       .\run-tests.ps1 --select-class parque.TarifarioTest   corre só os indicados (opções da consola JUnit)

$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$JunitVersion = '6.1.3'
$JunitSha256  = 'e62b96ac475dbcde8599ea905d088f65d90778f86e259b856a49fa5c4ea256ec'
$JunitJar     = "lib/junit-platform-console-standalone-$JunitVersion.jar"
$JunitUrl     = "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/$JunitVersion/junit-platform-console-standalone-$JunitVersion.jar"

$OutMain = 'out/cli/main'
$OutTest = 'out/cli/test'

[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

# 1. Descarregar a JUnit, se ainda não existir, e verificar o checksum
if (-not (Test-Path $JunitJar)) {
    Write-Host "A descarregar JUnit $JunitVersion..."
    New-Item -ItemType Directory -Force lib | Out-Null
    Invoke-WebRequest -Uri $JunitUrl -OutFile "$JunitJar.part" -UseBasicParsing
    Move-Item "$JunitJar.part" $JunitJar -Force
}
$hash = (Get-FileHash $JunitJar -Algorithm SHA256).Hash.ToLower()
if ($hash -ne $JunitSha256) {
    Remove-Item $JunitJar -Force
    throw "Checksum inválido para $JunitJar (obtido $hash). O ficheiro foi apagado; volta a correr o script."
}

# 2. Compilar código e testes
if (Test-Path 'out/cli') { Remove-Item 'out/cli' -Recurse -Force }

$mainSources = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object FullName
javac -encoding UTF-8 -d $OutMain @mainSources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$testSources = Get-ChildItem -Recurse -Filter *.java test | ForEach-Object FullName
javac -encoding UTF-8 -d $OutTest -cp "$OutMain;$JunitJar" @testSources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

# 3. Correr os testes (sem argumentos corre todos; com argumentos, ex. --select-class X, corre só esses)
$selecao = if ($args.Count -eq 0) { @('--scan-classpath', $OutTest) } else { $args }
java "-Dstdout.encoding=UTF-8" -jar $JunitJar execute --class-path "$OutMain;$OutTest" --details=tree --disable-banner @selecao
exit $LASTEXITCODE
