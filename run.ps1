param([string]$File = "input\wejscie.txt")
chcp 65001 | Out-Null
java -cp "out;lib\antlr-4.13.2-complete.jar" parking.Main $File