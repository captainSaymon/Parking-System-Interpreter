$ErrorActionPreference = "Stop"
$ANTLR = "lib\antlr-4.13.2-complete.jar"
chcp 65001 | Out-Null

Write-Host "1) Generowanie lexera i parsera z gramatyki..."
java -jar $ANTLR -encoding UTF-8 -no-visitor -package parking.generated `
     -Xexact-output-dir -o src\parking\generated grammar\Parking.g4
if ($LASTEXITCODE -ne 0) { throw "Błąd generowania ANTLR" }

Write-Host "2) Kompilacja..."
if (Test-Path out) { Remove-Item out -Recurse -Force }
New-Item -ItemType Directory out | Out-Null
$files = (Get-ChildItem src -Recurse -Filter *.java).FullName
javac -encoding UTF-8 -cp $ANTLR -d out $files
if ($LASTEXITCODE -ne 0) { throw "Błąd kompilacji" }

Write-Host "Gotowe."