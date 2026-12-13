package parking;

import org.antlr.v4.runtime.tree.TerminalNode;
import parking.generated.ParkingBaseListener;
import parking.generated.ParkingParser;

import java.time.Duration;
import java.time.LocalTime;
import java.util.*;

public class ParkingInterpreter extends ParkingBaseListener {

    // ---------- KONFIGURACJ ----------

    // konfiguracjs miejsc na prakingu
    private static final int TOTAL_CAPACITY = 5;
    private static final Map<String, Integer> SECTOR_CAPACITY = Map.of("A1", 5, "A2", 5, "B1", 5);

    // stan auta
    private static class Vehicle {
        LocalTime entry;
        boolean paid = false;
        String place, sector;
    }

    // stawka za godzine
    private int rate = -1;

    // aktywne pojazdy
    private final Map<String, Vehicle> vehicles = new HashMap<>();

    // liczba wolnych miejsc na sektr
    private final Map<String, Integer> freeInSector = new HashMap<>(SECTOR_CAPACITY);

    // usuwanie cydzuslowow dla leksera
    private static String strip(String s) {
        return s.substring(1, s.length() - 1);
    }



    // ---------- USTAWIANIE STAWKI ----------
    @Override
    public void exitSetPrice(ParkingParser.SetPriceContext ctx) {
        // pobranie tokenu INT
        rate = Integer.parseInt(ctx.INT().getText());
        System.out.println("[ADMIN] Ustawiono stawkę bazową: " + rate + " PLN/h. (Zapisano w bazie: RATE=" + rate + ")");
    }


    // ---------- WJAZD ----------
    @Override
    public void exitEntryProcess(ParkingParser.EntryProcessContext ctx) {
        // pobranie z tokenow numeru rejestracji oraz czasu
        String plate = strip(ctx.STRING().getText());
        String timeTxt = strip(ctx.TIME().getText());

        // liczenie wolnych miejsc
        int free = TOTAL_CAPACITY - vehicles.size();

        String head = "[ENTRANCE] Wykryto pojazd (s_in) -> Odczyt OCR: \"" + plate + "\" o " + timeTxt + " -> Weryfikacja pojemności (cap_check): ";

        // oblsuga duplikatu tablic, braku miejsc i poprawnego wzjadu
        if (vehicles.containsKey(plate)) {
            System.out.println("[ERROR] Pojazd \"" + plate + "\" jest już na parkingu.");
            return;
        }
        if (free <= 0) {
            System.out.println(head + "NEGATYWNA (Wolne miejsca: 0/" + TOTAL_CAPACITY + ").");
            System.out.println("[BLOCK] PARKING PEŁNY – Zablokowano wykonanie sygnału 'bar_in_up'. " + "Szlaban wjazdowy pozostaje zamknięty.");
            return;
        }

        Vehicle v = new Vehicle();
        v.entry = LocalTime.parse(timeTxt);
        vehicles.put(plate, v);
        System.out.println(head + "POZYTYWNA (Wolne miejsca: " + free + "/" + TOTAL_CAPACITY + ")"
            + " -> SYGNAŁ SPRZĘTOWY: Otwarto szlaban wjazdowy (bar_in_up)"
            + " -> Pojazd przejechał (car_in) -> Zamknięto szlaban (bar_in_down)"
            + " -> BAZA DANYCH: Dodano aktywny pojazd \"" + plate + "\" (Status: NIEOPŁACONY)");
    }


    // ---------- CZUJNIK MIEJSCA ----------
    @Override
    public void exitSensorParking(ParkingParser.SensorParkingContext ctx) {
        String place = ctx.ID(0).getText();
        String sector = ctx.ID(1).getText();
        String plate = strip(ctx.STRING().getText());

        // sprawdzanie wolnych mijesc w sekotrze wraz z aktualziacja
        Vehicle v = vehicles.get(plate);
        if (v == null) {
            System.out.println("[ERROR] Czujnik " + place + ": pojazd \"" + plate + "\" nie wjechał na parking.");
            return;
        }
        if (!SECTOR_CAPACITY.containsKey(sector)) {
            System.out.println("[ERROR] Nieznany sektor: " + sector);
            return;
        }
        if (freeInSector.get(sector) <= 0) {
            System.out.println("[ERROR] Sektor " + sector + " jest pełny.");
            return;
        }
        v.place = place;
        v.sector = sector;

        //zmniejszenie miejsc
        freeInSector.merge(sector, -1, Integer::sum);

        System.out.println("[SENSOR] Czujnik miejsca " + place + " (sektor " + sector
            + "): wykryto pojazd \"" + plate + "\" -> BAZA DANYCH: Automatycznie zaktualizowano wolne miejsca w "
            + sector + ": " + freeInSector.get(sector) + "/" + SECTOR_CAPACITY.get(sector));
    }

    // ---------- PŁATNOŚĆ ----------
    @Override
    public void exitPaymentProcess(ParkingParser.PaymentProcessContext ctx) {
        String plate = strip(ctx.STRING().getText());
        String timeTxt = strip(ctx.TIME().getText());
        Vehicle v = vehicles.get(plate);

        if (v == null) {
            System.out.println("[ERROR] Kasa: brak pojazdu \"" + plate + "\" w systemie.");
            return;
        }
        if (rate < 0) {
            System.out.println("[ERROR] Kasa: administrator nie ustawił stawki (cena ... za godzinę;).");
            return;
        }
        long minutes = Duration.between(v.entry, LocalTime.parse(timeTxt)).toMinutes();
        if (minutes < 0) {
            System.out.println("[ERROR] Kasa: czas płatności wcześniejszy niż czas wjazdu.");
            return;
        }

        // obliczanie czasu do platnosci (nalicza godzinami)
        long hours = Math.max(1, (minutes + 59) / 60);

        // znizka
        int discount = 0;
        String discountMsg = "";
        TerminalNode discId = ctx.ID();

        if (discId != null) {
            discount = Integer.parseInt(ctx.INT().getText());
            if (discount > 100) {
                System.out.println("[ERROR] Kasa: zniżka > 100%.");
                return;
            }
            discountMsg = " -> Czytnik kasy wykrył zniżkę: " + discId.getText() + " (-" + discount + "%)";
        }

        // obliczanie ceny z znizka
        double amount = rate * hours * (100 - discount) / 100.0;
        v.paid = true;

        System.out.println("[PAY] Kasa automatyczna (pay_scan): bilet dla \"" + plate + "\" o " + timeTxt
            + " -> Czas postoju: " + (minutes / 60) + "h " + (minutes % 60) + "m (rozliczono "
            + hours + " rozpoczęte godziny)" + discountMsg
            + String.format(Locale.US, " -> DO ZAPŁATY: %.2f PLN", amount)
            + " -> SYGNAŁ SPRZĘTOWY: Zatwierdzono płatność na terminalu (pay_exec)"
            + " -> BAZA DANYCH: Zmieniono status \"" + plate + "\" na OPŁACONY");
    }

    // ---------- WYJAZD ----------
    @Override
    public void exitExitProcess(ParkingParser.ExitProcessContext ctx) {
        String plate = strip(ctx.STRING().getText());
        String timeTxt = strip(ctx.TIME().getText());
        Vehicle v = vehicles.get(plate);

        // sprawdzanie istnienie auta oraz czy zaplacone jest
        String head = "[EXIT] Wykryto pojazd przy wyjeździe (s_out) -> Odczyt OCR: \"" + plate + "\"";
        if (v == null) {
            System.out.println(head + " -> Walidacja (val_check): NEGATYWNA (brak w systemie)");
            System.out.println("[BLOCK] Zablokowano wykonanie sygnału 'bar_out_up'.");
            return;
        }
        if (!v.paid) {
            System.out.println(head + " -> Walidacja (val_check): NEGATYWNA (Status: NIEOPŁACONY)");
            System.out.println("[BLOCK] Zablokowano wykonanie sygnału 'bar_out_up'. Szlaban wyjazdowy pozostaje zamknięty.");
            return;
        }

        // zwalnianie miejsc z sektoru
        String freed = "";
        if (v.sector != null) {
            freeInSector.merge(v.sector, 1, Integer::sum);
            freed = ", zwolniono miejsce " + v.place + " (Stan " + v.sector + ": "
                + freeInSector.get(v.sector) + "/" + SECTOR_CAPACITY.get(v.sector) + ")";
        }

        // usuwanie pojazdu z aktywnych pojazdow
        vehicles.remove(plate);
        System.out.println(head + " -> Walidacja (val_check): POZYTYWNA (Status: OPŁACONY)"
            + " -> SYGNAŁ SPRZĘTOWY: Otwarto szlaban wyjazdowy (bar_out_up)"
            + " -> Pojazd opuścił parking (car_out) o " + timeTxt
            + " -> Zamknięto szlaban (bar_out_down)"
            + " -> BAZA DANYCH: Wyrejestrowano \"" + plate + "\"" + freed + ".");
    }
}