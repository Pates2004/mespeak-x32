# mespeak — Android 32-bit

[English documentation](README.md)

mespeak 1.44.05-r47 to silnik zamiany tekstu na mowę dla Androida. Integracja
usługi, ustawień i JNI bazuje na eSpeak NG, a natywny syntezator oraz dane głosów
pochodzą z rozwijanego klasycznego eSpeak 1.44.05, z naszym polskim słownikiem.

Ta edycja obsługuje ABI `armeabi-v7a` i `x86` i używa identyfikatora `com.pates2004.mespeak.x32`.
Druga edycja jest dostępna w [mespeak](https://github.com/Pates2004/mespeak).
Obie mają te same funkcje i dane, a na liście aplikacji nazywają się mespeak.

## Zmiany r47

Mnożnik przyspieszenia można ustawić od ×1 do ×10. Domyślne ×3 zachowuje
dotychczasowe tempo. Dane głosowe mają wersję r47. Oba słowniki poprawiają
wymowę rodziny psychiatr…. Domyślny czyta via jako jedno słowo, a mydict
literuje via i wybrane skróty techniczne.

## Zmiany r46

Podgląd mowy usuwa zaplanowany limit czasu po otrzymaniu odpowiedzi silnika.
Jeśli silnik nie odpowie, limit nadal zadziała. Dane głosowe pozostają w wersji r44.

## Zmiany r45

Po przerwaniu przekazywania dźwięku eSpeak zatrzymuje generator i sprząta jego
stan raz. Bieżąca wypowiedź zachowuje wybrany głos, a zmiana listy języków
obowiązuje od następnego odczytu. Dane głosowe pozostają w wersji r44.

## Zmiany r44

Poprawiono akcent polskich rzeczowników, m.in. „sataniście”, których końcówki
były błędnie traktowane jak końcówki czasu przeszłego. Rzeczywiste błędy są
poprawione w obu słownikach. Domyślny zachowuje staranne akcenty wyjątkowe,
a śledzony w Git `mydict` udostępnia też opisany regularny, potoczny akcent
czasowników. Zachowano obie dotychczasowe wersje wymowy liczb. Dane mają znacznik
r44, aby aplikacja zainstalowała nowy domyślny słownik; zachowany świadomy import
nadal ma pierwszeństwo. Działanie aplikacji, interfejs i algorytmy szybkości
pozostają bez zmian.
Jednorazowa migracja dawnych importów rozpoznaje też domyślny słownik r42/r43,
aby go zastąpić zamiast pomylić ze słownikiem zaimportowanym przez użytkownika.

## Zmiany r43

Anulowanie żądania pozostaje skuteczne podczas wyboru głosu i wejścia do syntezy.
Po przerwaniu silnik zatrzymuje dalsze przekazywanie dźwięku i czyści oczekujący
stan syntezy, echa oraz polecenia głosu na wątku syntezy. Anulowane żądanie nie
zgłasza sukcesu ani błędu syntezy. Po nieudanej pierwszej inicjalizacji usługa może
ponowić próbę i odświeżyć katalog głosów bez wymuszania jej restartu. Wynik importu
słownika i jego okno komunikatu przetrwają odtworzenie aktywności, w aktualnym
języku interfejsu. Słowniki i algorytmy szybkości nie zmieniają się; dane zachowują
znacznik r42, więc aktualizacja aplikacji nie rozpakowuje ich ponownie. Nie deklarujemy
zmierzonej poprawy opóźnień ani baterii na fizycznym telefonie.

## Zmiany r42

Import używa systemowego wyboru dokumentu, również z Pobranych, i pokazuje
dostępny komunikat powodzenia lub błędu. Można wybrać plik `_dict` albo `pl.dict`,
który jest instalowany jako `pl_dict`. Aktualizacja danych i import odbywają się
przez przygotowanie kompletnych plików, dziennik i kopię poprzednich danych.
Przerwana operacja jest odzyskiwana przed użyciem silnika. Wyłączenie zachowywania
importów usuwa je dopiero przy udanej aktualizacji. Dostępność języka, domyślny
głos i podgląd mowy spójnie korzystają z dostępnego języka, również gdy włączony
jest tylko polski, a system jest angielski.

Domyślny słownik poprawia akcent rodziny Monika, używa starannego akcentu
w „muzyka” i „minimum” oraz polskiej afrykaty w liczbach 30/40/200. Liczby 20 i 300
są bez zmian. Alternatywny [mydict](mydict/README.pl.md) zawiera udokumentowany
potoczny styl akcentowania i starszą wymowę liczb. Oba słowniki mają te same
bieżące pozostałe poprawki. Aby włączyć alternatywę, zaimportuj `mydict/pl_dict`.
Aby wrócić do wersji domyślnej, pobierz `engine/espeak-data/pl_dict` z tego samego
tagu wydania i zaimportuj go. Zachowany świadomy import nadal ma pierwszeństwo
przed słownikiem dołączonym do aplikacji. To nadal jeden APK i jeden silnik;
te poprawki nie dodają usługi tła ani nie zmieniają algorytmów prędkości mowy.

## Zmiany r41

Zmieniono polską nazwę odczytywanego znaku ASCII `-` z „myślnik” na „minus”.
Sprawdzono i zachowano sześć pełnych nazw nawiasów okrągłych, kwadratowych
i klamrowych. Zmieniają się wyłącznie polski słownik, znacznik danych
i metadane wydania; interfejs i prędkość Androida pozostają bez zmian.

## Zmiany r40

Poprawiono rodziny `ziśc-`, `ziść-` i `ziszcz-`, również z przedrostkami,
np. `nieziszczalny`: mają twarde `z`, po którym wymawiane jest `i`.
To wymowa zgodna z hasłami WSJP
[`ziścić`](https://wsjp.pl/haslo/podglad/65243/ziscic) oraz
[`ziszczać się`](https://wsjp.pl/haslo/podglad/43703/ziszczac-sie).
Wydanie r40 zastępuje błędne zmiękczenie tej rodziny w r39.
Poprawka rodziny `sing` pozostaje zachowana.
Względem r39 zmieniają się tylko `pl_dict`, znacznik danych i metadane wydania.
Interfejs, prędkość, importy i algorytmy syntezy pozostają bez zmian.

## Zmiany r39

Zawężono polski wyjątek twardego `si` do rodzin `singl-`, `singiel-`,
`singel-` i `singapur-`, zachowując dotychczasową zgodność `singular-`.
`sing`, `singing`, `singer` i pokrewne formy mają dzięki temu miękkie polskie
`si`, a `single`, `singiel` i ich odmiany zachowują twardą wymowę.
W r39 błędnie zmiękczono też `zi` w rodzinie `nieziszcz-`; tę niepoprawną
językowo zmianę naprawia r40. R39 zmieniało wyłącznie dołączony `pl_dict`
i znacznik danych. Interfejs, tryby prędkości, obsługa importów i algorytmy
syntezy zachowały działanie r38.

## Zmiany r38

Przy kolejnych zwykłych wypowiedziach ten sam efektywny głos jest używany
ponownie, bez ponownego wczytywania głosu i słownika. Zmiana języka lub wariantu,
import danych, SSML, sterowanie osadzone, błędy i anulowanie unieważniają ten stan.
Zachowano zwykłe resetowanie generatora, echa i filtrów oddechu przy wyborze głosu.
Usunięto też stały limit katalogu, który mógł ukrywać dołączone głosy. Błędy
alokacji i odczytu katalogu przez JNI nie są traktowane jako poprawna inicjalizacja
pustej listy głosów.
Po syntezie zwalniane są referencje tekstu i odbiorcy dźwięku. Odrzucenie wyjścia
nie uruchamia zbędnej syntezy, a nieczytelny zainstalowany znacznik danych powoduje
odzyskanie zasobów z zachowaniem istniejącej polityki importów.

Słownik i wszystkie dołączone dane pozostają identyczne z r37. Ich osobny znacznik
wersji pozostaje r37, więc aktualizacja samej aplikacji nie wymusza rozpakowania
ich ponownie. Nie dodano pracy w tle; nie deklarujemy zmierzonej oszczędności baterii.
Wymowa, motywy, nazwy, ustawienia i algorytmy prędkości nie są zmieniane przez r38.

## Instalacja i ustawienia

Podpisany plik release znajduje się w
`D:\espeak-1.44.05-source\mespeak-x32\installfiles`.
`C:\work` jest używane wyłącznie wtedy, gdy dysk D: nie istnieje. Pierwsze otwarcie
instaluje dołączone dane głosów przed wyświetleniem list, z wybranymi wszystkimi
językami. Można przejść z aplikacji do systemowych ustawień zamiany tekstu na
mowę; przy niedostępnej stronie producenta dostępne są bezpieczne przejścia
do ustawień dostępności lub ustawień ogólnych. Podgląd Powiedz/Stop używa
mespeak bez przestawiania domyślnego silnika Androida.

Domyślnie zaznaczona opcja pokazuje ikonę w launcherze. Ukrycie ikony nie
wyłącza syntezatora i nie usuwa go z ustawień TTS. Modulacja reguluje zmienność
wysokości mowy; nie jest tym samym co podstawowa wysokość głosu.

Interfejs jest polski, gdy główny język systemowy jest polski; dla wszystkich
innych jest angielski, również gdy polski występuje jako drugi język na liście.
Motyw domyślnie podąża za systemem, ale można wymusić jasny albo ciemny.
Opcjonalne podpowiedzi można wyłączyć bez utraty niezbędnych etykiet, wartości,
komunikatów błędów i ostrzeżeń. Zmiana motywu zachowuje tekst do odsłuchu.

Katalog zawiera 104 warianty z eSpeak NG 1.52.0; plik `fast` dostosowano do
składni klasycznego silnika. Katalog głosów i natywny silnik inicjalizują się
raz na proces, więc samo otwarcie ustawień nie resetuje trwającej syntezy.

## Prędkość

Dostępne są trzy tryby:

- Płynny — domyślny w nowych ustawieniach, do 450 SNM razy mnożnik. Do 300 SNM
  pracuje silnik natywny; powyżej zachowuje tę samą artykulację, a Sonic
  stopniowo skraca dźwięk.
- Standardowy — dotychczasowy zakres bazowy 80–450 SNM i dotychczasowe zachowanie.
- Podkręcanie — mnoży wybrane tempo. Mnożnik ×1 używa zwykłego zakresu.

Dotychczasowy zapisany tryb i efektywna prędkość są zachowywane. Wyjątek:
stare podbite ustawienie o bazie poniżej 80 przechodzi na tryb płynny, aby
zachować rzeczywistą prędkość, zamiast wymuszać skok do 240 SNM. Ręczna zmiana
trybu zachowuje prędkość, o ile mieści się ona w zakresie nowego trybu.
Podsumowanie i suwak pokazują tę samą efektywną wartość.

Osobna opcja ignorowania prędkości żądanej przez Androida/TalkBack/inne klienty
pozostaje domyślnie wyłączona i działa we wszystkich trybach.

## Słownik i aktualizacje

r37 poprawia dźwięczność spółgłosek w nazwach nawiasów kwadratowych i `²`,
dodaje krótkie przerwy zależne od prędkości między słowami istniejących
wielowyrazowych nazw znaków, w tym `u zamknięte`, oraz koryguje błędne
zapisy fonetyczne istniejących symboli. Rozdzielono też słowa w składanych
nazwach znaków z akcentami i wielkich liter. Uzgodnione nazwy pozostają zachowane.
Zachowano spółgłoskę BOY w liczbach 30/40/200, niezmienione 300,
uproszczenia rodzin 50/60/90, słyszalne `ć` w `sześćset`/600 oraz staranną
wymowę rodziny `pierwsz-`. Wydanie r37 zmieniało dane słownika, bez zmian
w logice aplikacji i syntezatora. Motywy, wybór języka oraz tryby prędkości
pozostają bez zmian. Istniejący wpis nazwy spacji nierozdzielającej nie jest
osiągalny podczas syntezy; to wydanie nie oznacza, że każdy znak jest zawsze
odczytywany. Wewnętrzne literowanie rzadkich ligatur pozostaje bez przebudowy.
Zachowane własne importy słowników nadal mogą zastępować dane dołączone
do aplikacji.

Domyślnie zachowywane są ręcznie importowane słowniki, również te zastępujące
plik dołączony do aplikacji. Wyłączenie tej opcji działa przy następnej
aktualizacji danych; nie usuwa importów natychmiast. Dawne importy są
przenoszone bez porzucania danych użytkownika, również po odblokowaniu telefonu.

Historia: r29 — rodzina bezinteres-; r30 — stabilniejsza ikona/ostatnie aplikacje,
ustawienia TTS, modulacja i podgląd; r31 — poprawki ci oraz zachowanie importów;
r32 — przełącznik zachowania importów; r33 — ignorowanie prędkości klienta.
r34 wprowadziło zmiany słownika, wyglądu i trybów prędkości; r35 koryguje
wymowę rodzin 50/60/90, zachowując wybraną wymowę 600. r36 przywraca
wybrane spółgłoski BOY w zapisie cyfrowym 30/40/200. r37 poprawia wymowę
istniejących wielowyrazowych nazw znaków i nazw nawiasów kwadratowych.

## Kompilacja i podpis

Wymagane są JDK 17 oraz wersje SDK, NDK i CMake z `build.gradle`.
Materiały kompilacji są w `D:\work\Workspace\mespeak-x32`:
`build`, `.gradle` i `.cxx`. Wygenerowane zasoby słownika pochodzą z centralnego
`build/generated`, a wrapper Windows sam ustawia ścieżkę pamięci podręcznej.
Finalne APK są w lokalnym `installfiles` przy tym repozytorium, wcześniejsze wydania
w `D:\work\Snapshots\mespeak-x32`. Audyty są w `D:\work\Forme\mespeak-x32`,
a zbędne pliki kompilacji w `D:\work\Trash\mespeak-x32`.
Dysk C: jest używany wyłącznie wtedy, gdy dysk D: nie istnieje.
Kompilacja deweloperska: `gradlew.bat assembleDebug`.
Podpisany release: `powershell -ExecutionPolicy Bypass -File build-release.ps1`.
Skrypt pobiera klucze z sąsiedniego katalogu `signing`, którego nie wolno
publikować w repozytorium. Finalny podpisany APK przenosi do `installfiles`,
bez identycznej drugiej kopii w katalogu kompilacji.

Wydania od r28 są optymalizowanymi kompilacjami release, bez diagnostycznego
logowania Java/JNI. Linia podpisów umożliwia aktualizację z dawnego certyfikatu
r27 o nazwie Android Debug do trwałego certyfikatu Pates2004 na nowszych
Androidach. Nazwa historycznego certyfikatu nie oznacza, że aktualny APK jest
kompilacją debug. SHA256 trwałego certyfikatu:
`2928C21E152E9FD245A5F423F0A11BD8FD658C09282684481C82EDF599E9E055`.

## Licencje

Źródła i dane eSpeak: GPLv3, patrz `LICENSE-eSpeak.txt`. Pliki integracji
androidowej zachowują oryginalne informacje o prawach autorskich i Apache 2.0.
