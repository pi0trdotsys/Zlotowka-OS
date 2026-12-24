<div align="center">

<img src="docs/icon.svg" width="96" alt="">

# Złotówka OS

**Budżet w złotych na Androida: pokazuje, ile możesz dziś wydać po odłożeniu pieniędzy na cele.**

[🇬🇧 English](README.md) · 🇵🇱 Polski

[![CI](https://github.com/pi0trdotsys/Zlotowka-OS/actions/workflows/ci.yml/badge.svg)](https://github.com/pi0trdotsys/Zlotowka-OS/actions/workflows/ci.yml)
[![Wydanie](https://img.shields.io/github/v/release/pi0trdotsys/Zlotowka-OS)](https://github.com/pi0trdotsys/Zlotowka-OS/releases/latest)
![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&logoColor=white)
[![Licencja](https://img.shields.io/github/license/pi0trdotsys/Zlotowka-OS)](LICENSE)

[**Pobierz**](https://github.com/pi0trdotsys/Zlotowka-OS/releases/latest) · [Historia zmian](CHANGELOG.md) · [Zgłoś problem](https://github.com/pi0trdotsys/Zlotowka-OS/issues)

</div>

Złotówka OS śledzi dochody i wydatki i powstała z myślą o polskiej codzienności: Żabka, bilet na komunikację miejską, wypłata 10-tego. Wpisujesz, ile zarabiasz i ile chcesz odłożyć, a aplikacja dzieli resztę na dni. Każdy wydatek to zapis w rejestrze, a każda zaoszczędzona złotówka podnosi Puls oszczędzania. Aplikacja jest po polsku i po angielsku.

W repozytorium jest natywna aplikacja na Androida w [`android/`](android) i, w [`src/`](src), webowa makieta, na podstawie której powstała.

## Zrzuty ekranu

| ![Pulpit: ile zostało do końca miesiąca i ile to jest na dzień, Puls oszczędzania oraz wpływy i wydatki z ostatnich 7 dni](docs/screenshots/pl/02-dashboard.png) | ![Nowy wydatek: przełącznik między wydatkiem a dochodem, kwota, data, kategoria, opis oraz karta albo gotówka](docs/screenshots/pl/03-add-expense.png) | ![Budżet: plan miesiąca, ile zostało w każdej kategorii i podpowiedź, na czym oszczędzić](docs/screenshots/pl/05-budget.png) | ![Cele: cel główny, nagrody i co zmniejszyć, żeby dojść do niego szybciej](docs/screenshots/pl/06-goals.png) |
|:---:|:---:|:---:|:---:|
| Pulpit | Nowy wydatek | Budżet | Cele |

<details>
<summary>Więcej ekranów</summary>

| ![Ekran startowy: Grosik, maskotka w kształcie monety, nazwa aplikacji, zdanie o historii złotego i logo NullPointer Studio](docs/screenshots/pl/01-splash.png) | ![Kategorie z limitami miesięcznymi](docs/screenshots/pl/04-categories.png) | ![Szczegóły celu: prognoza i historia wpłat](docs/screenshots/pl/07-goal-detail.png) | ![Porównanie tego tygodnia z poprzednim](docs/screenshots/pl/08-comparisons.png) | ![Ustawienia: powiadomienia i aktualizacje](docs/screenshots/pl/09-settings.png) |
|:---:|:---:|:---:|:---:|:---:|
| Start | Kategorie | Szczegóły celu | Porównania | Ustawienia |

</details>

*Zrzuty z telefonu z Androidem 17. Budżet jest zmyślony.*

## Funkcje

- **Limit na dziś.** Wpisujesz szacowane miesięczne zarobki, a aplikacja odejmuje to, co idzie na cele, i dzieli resztę przez dni do końca miesiąca.
- **Wydatki i dochody.** Kwota, kategoria, data oraz karta albo gotówka. Wpisy można dodawać wstecz, poprawiać, usuwać i filtrować.
- **Kategorie z limitami.** Każda ma własne emoji, kolor i limit miesięczny, a pasek pokazuje, ile z niego zużyto lub o ile go przekroczono. Dochody mają osobne kategorie.
- **Cele oszczędnościowe.** Termin, kwota miesięczna, szybkie dopłaty, nagrody za 25, 50, 75 i 100% oraz prognoza na podstawie wpłat, które naprawdę robisz.
- **Podpowiedzi, co ograniczyć.** Na przykład „Rozrywka −60 zł/mies., szybciej o 2 tyg.”. Jedno dotknięcie obniża limit tej kategorii i dodaje różnicę do celu.
- **Puls oszczędzania, 0–100.** Jeden wynik za trzymanie się limitów, oszczędzanie i dni bez wydatków impulsowych, z odznakami za serię. Razem z nim zmienia się nastrój Grosika, maskotki w kształcie monety.
- **Porównania.** Tydzień do tygodnia, miesiąc do miesiąca, kategoria po kategorii i Twój najdroższy dzień tygodnia.
- **Powiadomienia z własnym dźwiękiem.** Podsumowanie dnia, raport tygodnia, wskazówka rano, zdobyte nagrody i wieczorne przypomnienie, jeśli nic jeszcze nie wpisano.
- **Widżet na ekran główny w czterech rozmiarach.** Ile zostało na dziś, Puls, wykres z 7 dni i wydatek 10, 20 lub 50 zł dodany bez otwierania aplikacji.
- **Po polsku i po angielsku.** Aplikacja mówi językiem telefonu albo tym, który wybierzesz w ustawieniach.
- **Aktualizacje z wnętrza aplikacji.** Z pełną listą zmian, także z pominiętych wersji.

## Jak zacząć

### Instalacja

1. Na telefonie z Androidem 8 lub nowszym pobierz plik APK z [najnowszego wydania](https://github.com/pi0trdotsys/Zlotowka-OS/releases/latest) i go otwórz. Za pierwszym razem Android poprosi o zgodę na instalację. Z komputera: `adb install zlotowka-os-<wersja>-debug.apk`.
2. Aplikacja startuje pusta, z domyślnymi kategoriami. Na ekranie **Budżet** dotknij **Ustaw zarobki** i wpisz szacowane miesięczne zarobki.
3. Na ekranie **Cele** dodaj, na co odkładasz i ile miesięcznie. Od teraz pulpit pokazuje, ile zostało na dziś.

Pliki w wydaniach to wersje debug, przeznaczone do instalacji poza Sklepem Play.

### Aktualizacja

Po otwarciu, najwyżej co 6 godzin, aplikacja sprawdza, czy jest nowa wersja, i pokazuje, co się zmieniło od tej, którą masz. Raz na dobę sprawdza też w tle, także gdy nikt jej nie otwiera, i wysyła jedno powiadomienie na wersję: z listą zmian i przyciskiem **Zaktualizuj**. Powiadomienia wyłączysz przełącznikiem w sekcji **Aktualizacje**. Dotknij **Zaktualizuj** i potwierdź, jeśli Android zapyta; dane zostają. Możesz też sprawdzić ręcznie w ustawieniach.

Wersje starsze niż 1.4.0 jeszcze tego nie potrafią. Zainstaluj na nich raz najnowszy plik APK; wpisy zostaną.

### Budowanie ze źródeł

Potrzebne są JDK 21 i Android SDK (platforma 36).

```bash
git clone https://github.com/pi0trdotsys/Zlotowka-OS.git
cd Zlotowka-OS/android
./gradlew assembleDebug
```

Plik APK powstaje w `android/app/build/outputs/apk/debug/`. Możesz też otworzyć folder `android/` w Android Studio.

## Jak to liczy

- **Limit na dziś.** Szacowane zarobki minus miesięczne kwoty na cele, minus to, co już wydano w tym miesiącu, podzielone przez liczbę pozostałych dni.
- **Puls oszczędzania.** 40% to trzymanie się limitów kategorii, 30% to część dochodów, której nie wydano, a 30% to seria dni bez wydatku w kategorii oznaczonej jako impulsowa (pełna punktacja po 30 dniach).
- **Odznaki** są za 3, 7, 14 i 30 takich dni: Pierwszy Grosz, Oszczędny, Twarda Waluta i Żelazny Budżet.
- **Prognoza celu** opiera się na średnich wpłatach z ostatnich dwóch miesięcy, a nie na zaplanowanej kwocie.
- **Kwoty** są zapisywane w groszach jako liczby całkowite, więc nic nie ginie na zaokrągleniach.

## Wygląd

Budżet jest potraktowany jak panel sterowania: ciemne tło, jeden mocny kolor dla każdego znaczenia i cyfry równej szerokości.

| Kolor | Wartość | Do czego służy |
|---|---|---|
| Grafitowa noc | `#14161A` | Tło |
| Neonowa limonka | `#C8F751` | Akcent, wpływy i wszystko w limicie |
| Cyjan | `#6FE3E1` | Oszczędności |
| Koral | `#F2704E` | Przekroczone limity i wydatki |

Teksty są złożone krojem Space Grotesk, a kwoty krojem JetBrains Mono. Ekran startowy pokazuje Grosika z ciekawostką o złotówce i podpis NullPointer Studio.

## Prywatność

- Bez konta, bez reklam i bez analityki.
- Wpisy, cele i budżet zostają w bazie na telefonie. Może je objąć kopia zapasowa Androida.
- Aplikacja używa internetu tylko do aktualizacji: po otwarciu i raz na dobę w tle pyta GitHuba o nowe wersje, a pobiera je za Twoją zgodą. Nie wysyła niczego z budżetu; jak każda strona, GitHub widzi Twój adres IP.

## Technologie

- **Aplikacja:** Kotlin, Jetpack Compose z Material 3, Navigation Compose, Coroutines i Flow.
- **Dane:** Room dla wpisów i celów, DataStore dla ustawień.
- **Praca w tle i ekran główny:** WorkManager dla powiadomień i widżetu, Glance dla samego widżetu.
- **Webowa makieta:** TypeScript, React, TanStack Start i Router, Tailwind CSS.

## Dla deweloperów

Te same sprawdzenia działają w CI:

```bash
cd android && ./gradlew testDebugUnitTest assembleDebug   # aplikacja
bun install && bun run lint && bun run build              # makieta, w głównym folderze
```

`bun run dev` uruchamia makietę w przeglądarce. Jest w niej też strona ze specyfikacją, na podstawie której powstała aplikacja (`/dokumentacja`).

| Ścieżka | Co tam jest |
|---|---|
| `android/app/src/main/java/pl/nullpointerstudio/zlotowka/data/` | Encje i zapytania Room, repozytorium, ustawienia |
| `…/domain/` | Obliczenia bez Androida: kwoty, Puls, cele, porównania |
| `…/ui/` | Motyw, komponenty, nawigacja, ekrany, ekran startowy, maskotka |
| `…/notifications/` | Kanały i zaplanowane powiadomienia, przywracane po restarcie |
| `…/widget/` | Widżet i szybki wydatek |
| `…/update/` | Aktualizacje z wnętrza aplikacji |
| `src/` | Webowa makieta: sześć ekranów, widżet i kolory |

## Status projektu

Projekt aktywny. Znane ograniczenia:

- Kwoty są tylko w złotych.
- Nie ma eksportu ani importu danych.
- Przełącznik **Dźwięk powiadomień** w ustawieniach na razie nic nie zmienia. Dźwięk wyłączysz w ustawieniach powiadomień Androida.
- Szybki wydatek z widżetu zapisuje się jako jedzenie opłacone kartą; można to zmienić w aplikacji.

## Licencja

[MIT](LICENSE). Kroje Space Grotesk i JetBrains Mono są na licencji SIL Open Font License 1.1.
