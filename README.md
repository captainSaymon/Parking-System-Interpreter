.\build.ps1                 # tylko po zmianie gramatyki lub kodu Javy
.\run.ps1                   # uruchamia input\wejscie.txt
.\run.ps1 input\blad.txt    # uruchamia dowolny inny plik


po build.ps1 można wygenrować drzewo oraz tokeny
java -cp "out;lib\antlr-4.13.2-complete.jar" org.antlr.v4.gui.TestRig parking.generated.Parking start -gui input\wejscie.txt
java -cp "out;lib\antlr-4.13.2-complete.jar" org.antlr.v4.gui.TestRig parking.generated.Parking start -tokens input\wejscie.txt