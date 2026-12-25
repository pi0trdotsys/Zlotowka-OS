# Lista zmian

Aplikacja pokazuje te opisy przed aktualizacją, dlatego są pisane zwykłym językiem. Przy wydaniu sekcja z numerem wersji trafia
do opisu na GitHubie. Starsze wersje są w [wydaniach](https://github.com/pi0trdotsys/Zlotowka-OS/releases).

## 1.5.1

- „+” na widgecie zawsze otwiera dodawanie wydatku, a potem działa też „Pulpit” na dolnym pasku. Wcześniej, gdy aplikacja czekała na liście ostatnich, „+” pokazywał ekran otwarty jako ostatni.
- Powiadomienia otwierają właściwy ekran także wtedy, gdy aplikacja jest już otwarta. Na przykład przypomnienie o wydatkach od razu pokazuje dodawanie.
- Przełącznik „Dźwięk powiadomień” w Ustawieniach naprawdę wycisza podsumowania, raporty, wskazówki, przypomnienia i odznaki. Wcześniej nic nie zmieniał. Powiadomienie o nowej wersji nadal ma dźwięk.
- Opis zmian jest tylko w języku aplikacji. Wcześniej wersje opisane po polsku i po angielsku pokazywały oba opisy naraz, także w powiadomieniu.

### English

- The “+” on the widget always opens a new expense, and “Home” in the bottom bar works afterwards. Before, when the app was waiting in the recent apps, “+” showed the screen that was open last.
- Notifications open the right screen also when the app is already open. For example, the reminder about expenses goes straight to a new expense.
- The “Notification sound” switch in Settings really turns off the sound of summaries, reports, tips, reminders and badges. Before, it changed nothing. The notification about a new version still has its sound.
- The list of changes is only in the language of the app. Versions described in Polish and in English used to show both at once, also in the notification.

## 1.5.0

- Aplikacja mówi też po angielsku. Język jest taki jak w telefonie, a w Ustawieniach możesz wybrać inny. Twoje wpisy, kategorie i cele zostają bez zmian.
- Raz na dobę aplikacja sprawdza w tle, czy jest nowa wersja, i wysyła powiadomienie z listą zmian i przyciskiem „Zaktualizuj”. Przełącznik jest w sekcji „Aktualizacje”.
- Widget od razu pokazuje każdy wydatek, także kilka dodanych jeden po drugim. Wcześniej drugi pojawiał się na nim dopiero po pewnym czasie, nawet po pół godzinie.
- Ciekawostka na ekranie startowym nie myli już banknotu 20 zł: jest na nim Bolesław I Chrobry.
- Aplikacja otwiera się bez mignięcia: Grosik czeka na środku ekranu i jednym skokiem wraca na swoje miejsce.
- Na ekranie startowym i w Ustawieniach, w części „O aplikacji”, jest logo NullPointer Studio.
- Trzy inne ciekawostki też są poprawione, na przykład ta o pierwszych polskich pieniądzach papierowych: są z 1794 roku.

### English

- The app speaks English too. It follows the language of the phone, and you can pick another one in Settings. Your entries, categories and goals stay as they were.
- Once a day the app checks in the background for a new version and sends a notification with the list of changes and an “Update” button. The switch is in the “Updates” section.
- The widget shows every expense at once, also several added one after another. Before, the second one appeared on it only after a while, even half an hour.
- The fact about the 20 zł banknote on the start screen is right now: the banknote shows Bolesław I the Brave.
- The app opens without a flicker: Grosik waits in the middle of the screen and hops back to its place in one jump.
- The NullPointer Studio logo is on the start screen and in Settings, under “About”.
- Three other facts are corrected too, for example the one about the first Polish paper money: it is from 1794.

## 1.4.0

### Aktualizacje w aplikacji

- Nowe wersje instalujesz prosto ze Złotówki, bez szukania plików na GitHubie. Aplikacja sama powie, że jest nowa wersja, i pokaże pełną listę zmian. Możesz też sprawdzić to w Ustawieniach.
- Aplikacja ma od tej wersji dostęp do internetu. Używa go tylko do sprawdzania i pobierania nowych wersji. Wydatki, cele i budżet zostają w telefonie.

### Kwoty liczone poprawnie

- Kilka szybkich wpłat na cel sumuje się do ostatniej złotówki. Wcześniej wpłaty mogły się nadpisywać i część pieniędzy znikała z celu.
- Kwoty wpisane ze spacją albo kropką, np. „6 000” i „1.234,50”, zapisują się poprawnie. Wcześniej mogły zapisać się jako 0 zł.
- „Odłóż resztę” nie odłoży tych samych pieniędzy drugi raz.
- Dzisiejsze wydatki odejmują się od dziennego limitu raz, a nie dwa razy.
- Wypłata większa niż stan celu nie psuje już jego historii.

### Cele i budżet

- Nagroda za 25, 50, 75 i 100% celu pojawia się dopiero po osiągnięciu progu.
- Przewidywana data celu wynika z Twoich wpłat z ostatnich 2 miesięcy, a nie z całej historii.
- Cel ustawiony jako główny jest widoczny w Budżecie.
- „Zastosuj” nie obniża limitu, który jest już przekroczony.
- Usunięte kategorie domyślne nie wracają po ponownym uruchomieniu.

### Raporty, serie i widget

- Raport tygodnia porównuje 7 ostatnich pełnych dni z poprzednimi 7.
- Nowa osoba zaczyna od zera, a nie od serii 90 dni i kompletu odznak.
- Dni i tygodnie liczą się według kalendarza, także przy zmianie czasu.
- Widget odświeża się zaraz po zapisaniu wydatku, a szybki wydatek nie trafia do usuniętej kategorii.
- Edycja wpisu nie zmienia BLIKA ani przelewu na kartę.
- Między północą a 2:00 można wybrać dzisiejszą datę.
