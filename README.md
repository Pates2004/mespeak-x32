> Current signed APKs are in this checkout's `installfiles`. Build/diagnostic files are in `D:\work\Workspace\mespeak-x32`, internal audits in `D:\work\Forme\mespeak-x32`, prior versions in `D:\work\Snapshots\mespeak-x32`, and disposable generated files in `D:\work\Trash\mespeak-x32`. Use the same layout under `C:\work` only if drive D: does not exist.

# mespeak x32

[Polska dokumentacja](README.pl.md)

`mespeak x32` is the 32-bit Android Text-to-Speech edition of
[`mespeak`](https://github.com/Pates2004/mespeak), based on eSpeak
1.44.05-r61. It keeps the same TTS service, settings, JNI integration, native
engine and current Polish dictionary as the 64-bit edition.

Both Polish dictionaries in r61 restore the earlier pronunciation of the neutral word family.

W r61 oba polskie słowniki przywracają wcześniejszą wymowę rodziny neutral.

In r60, both Polish dictionaries pronounce separate vowels in
words such as laurka, neutralny, naumyślnie and niezaufany.

W r60 oba polskie słowniki rozdzielają samogłoski w słowach takich jak
laurka, neutralny, naumyślnie i niezaufany.

In r59, both Polish dictionaries pronounce separate a and u in words
such as hydraulik, hydraulika and hydrauliczny.

W r59 oba polskie słowniki rozdzielają a i u w słowach takich jak
hydraulik, hydraulika i hydrauliczny.

Both Polish dictionaries in r58 pronounce separate e and u in forms
such as kreuje, kreująca and wykreuje.

W r58 oba polskie słowniki rozdzielają e i u w formach takich jak
kreuje, kreująca i wykreuje.

Release r57 pronounces separate a and u in nauszny, nauszne,
nausznik and related words in both Polish dictionaries.

W r57 oba polskie słowniki rozdzielają a i u w wyrazach nauszny,
nauszne, nausznik i ich odmianach.

Release r56 reads micro and mini as words in microSD, miniSD and
related card names in the optional Polish dictionary. The SD designation
is still spelled letter by letter. The [current mydict](mydict/README.md) reads micro as the same word typed on its own in the Polish voice.

W r56 opcjonalny słownik czyta „mikro” i „mini” jako słowa w nazwach
microSD, miniSD i pokrewnych, a końcowe oznaczenie SD literuje. [Bieżący mydict](mydict/README.pl.md) czyta „micro” jak samodzielnie wpisane „micro” w polskim głosie.

Release r55 updates the optional Polish dictionary with more SD card
abbreviations, including SDHC, microSDXC and miniSD.

W r55 opcjonalny słownik literuje więcej oznaczeń kart SD,
m.in. SDHC, microSDXC i miniSD.

Release r54 extends the separate a and u vowels to every Polish word starting
with Paulin. The optional dictionary spells additional technical abbreviations.

W r54 a i u są czytane osobno w całej rodzinie zaczynającej się od Paulin.
Słownik alternatywny literuje dodatkowe skróty techniczne.

Release r53 pronounces separate a and u vowels in Paulin, Paulina,
Paulinka and their inflections, regardless of capitalization.

W r53 a i u w wyrazach Paulin, Paulina i Paulinka są czytane osobno,
także w odmianach i niezależnie od wielkości liter.

Release r52 pronounces both written l letters in “paullinia” and its forms.

W r52 zapis ll w „paullinia” i jego odmianie jest czytany jako dwa l.

Release r51 pronounces both spellings of the Polish plant name “paulinia”
and “paullinia” with one l.

W r51 nazwa rośliny „paulinia” jest wymawiana z jednym l, również
w zapisie „paullinia” i jego odmianie.

Release r50 fixes the Polish nasal consonant in words such as “przeciętna”
and “pamiętna”. The optional dictionary reads SATA as a word.

W r50 poprawiono nosowe „n” w słowach takich jak „przeciętna” i „pamiętna”.
Słownik alternatywny czyta SATA jako słowo.

Release r49 gives all three additional pauses the same range, 0–1000 ms
with 10 ms steps and a default of 0 ms.

W r49 każda dodatkowa przerwa ma zakres 0–1000 ms, krok 10 ms i domyślną
wartość 0 ms.

Release r48 adds adjustable extra pauses between words (0–300 ms), after
phrases (0–500 ms) and after sentences (0–1000 ms). All three default to 0 ms
and use 10 ms steps. The engine provides its natural rhythm by default. Sonic
processes the inserted silence with the rest of the generated audio.

W r48 można ustawić dodatkowe przerwy między słowami (0–300 ms), po frazie
(0–500 ms) i po zdaniu (0–1000 ms). Domyślna wartość to 0 ms, a krok wynosi
10 ms. Przy zerze silnik zachowuje naturalny rytm mowy. Sonic przetwarza
dodatkową ciszę razem z pozostałym dźwiękiem.

Release r47 adds a ×1–×10 speed multiplier with a default of ×3, preserving existing
preferences. Bundled voice data now use r47. Both Polish dictionaries correct the
psychiatr… family. The standard dictionary reads via as one word, while mydict
spells via and selected technical acronyms letter by letter.

Release r46 clears the preview connection timer as soon as the engine responds.
The timeout still handles a connection that never responds. Bundled voice data
stay at r44.

Release r45 avoids repeating synthesis cleanup when eSpeak has already stopped
the generator after a canceled audio callback. A request keeps its selected
voice while changes to the language catalog take effect on subsequent requests.
Bundled voice data stay at r44.

Release r44 corrects Polish noun stress, including `sataniście`, without treating
noun endings as past-tense verb endings. Genuine errors are corrected in both
dictionaries. The default retains careful exceptional stress; the tracked
`mydict` alternative also offers the documented regular colloquial verb stress.
The two existing number styles are preserved. Bundled data advance to r44 so
the new default dictionary is installed; preserved explicit imports still take
precedence. Application behavior, UI and speed algorithms are unchanged.
One-time legacy import migration also recognizes the previous r42/r43 bundled
dictionary, so it is replaced rather than mistaken for a user import.

Release r43 preserves request cancellation through voice setup and native entry,
stops further output after cancellation, and clears pending native resume/echo/voice
state on the synthesis thread. Canceled requests do not report successful completion
or a synthesis error. Failed initial engine wrappers can retry initialization and
refresh their voice catalog without requiring a service restart. Dictionary imports
retain their success/error result across activity recreation, including the result
dialog, using the current interface language. Speed algorithms and dictionaries
are unchanged; bundled data keep their r42 marker, so this app update does not
re-extract them. No physical-device latency or battery improvement is claimed.

Release r42 uses Android's document picker to import dictionaries from Downloads
and other document providers, with success/error feedback in Polish and English.
Choose a normal `_dict` file or `pl.dict` (imported under its engine name `pl_dict`).
Data refresh and import are staged, journalled and recovered before the engine
uses them; failed publication keeps the previous data/imports for rollback.
Turning off import preservation discards imports only after a successful refresh.
Language availability, default voice selection and preview now agree when the
system language is disabled and another language, such as Polish, is enabled.

The bundled Polish dictionary corrects Monika-family stress, uses careful stress
in `muzyka` and `minimum`, and uses the Polish affricate in numeric 30/40/200.
20 and 300 are unchanged. The tracked [mydict](mydict/README.md) alternative uses
the documented colloquial stress style and the older numeric pronunciation;
both dictionaries contain the current unrelated pronunciation fixes. Import
`mydict/pl_dict` to use that alternative. To restore this release's default,
download `engine/espeak-data/pl_dict` from the same release tag and import it.
Existing explicit imports continue to override bundled dictionaries when preserved.
There is one APK and one native engine; no background service or synthesis-rate
algorithm has been added by these maintenance changes.

Release r41 renames the spoken Polish name of the ASCII hyphen-minus `-`
from `myślnik` to `minus`. The six full round/square/curly bracket names
were verified and retained. This update changes only the Polish dictionary,
its data marker and release metadata; Android UI and speed behavior are unchanged.

Release r40 corrects the Polish `ziśc-`, `ziść-` and `ziszcz-` families,
including prefixed forms such as `nieziszczalny`, to hard `z` followed by `i`.
This follows the WSJP pronunciations of
[`ziścić`](https://wsjp.pl/haslo/podglad/65243/ziscic) and
[`ziszczać się`](https://wsjp.pl/haslo/podglad/43703/ziszczac-sie).
It supersedes r39's mistaken soft-`zi` change; the `sing` correction is retained.
Only `pl_dict`, the data-version marker and release metadata change from r39.
App/UI, speed modes, imports and native synthesis algorithms are unchanged.

Release r39 narrows the Polish hard-`si` exception to `singl-`, `singiel-`,
`singel-` and `singapur-`, while preserving the existing `singular-` behavior.
`sing`, `singing`, `singer` and related forms therefore use Polish soft `si`;
`single`, `singiel` and their inflections keep the hard pronunciation.
Release r39 also mistakenly softened `nieziszcz-`; that part was linguistically
incorrect and is corrected by r40. Its only changed bundled files were
`pl_dict` and the data-version marker. App/UI, speed modes, imports and native
synthesis algorithms retained r38 behavior.

Release r38 reuses an unchanged effective voice for ordinary consecutive requests,
avoiding repeated voice/dictionary loading. Language/variant changes, data imports,
SSML or embedded controls, failures and cancellation invalidate that reuse.
The normal generator/echo and breath-filter resets are retained, so reuse does
not skip those parts of voice selection. A fixed catalog limit that could hide
bundled voices is removed; allocation and JNI enumeration failures are handled
without publishing a successful empty metadata cache.
Request callbacks/text are released after synthesis, rejected output is handled
before unnecessary work, and an unreadable installed data marker triggers recovery.
The dictionary and all bundled data remain exactly r37; their separate data
version stays r37, so this app-only update does not require re-extracting them.
There is no new background worker and no claim of measured battery savings.

Speech-rate settings offer smooth, standard and boost modes. Standard uses
80–450 WPM. Smooth starts with native synthesis and introduces Sonic over 300
WPM. Boost multiplies the selected rate. The default ×3 retains the previous
range. ×1 uses the ordinary range, and higher multipliers extend the range
up to 450 WPM times the multiplier. Changing modes preserves speed where
possible. The option to ignore Android's requested rate remains independent.

Appearance follows the system by default, with explicit light and dark
overrides. The primary system language selects Polish only when it is Polish;
all other primary languages select English. Optional usage hints can be hidden
without removing essential labels, setting values, errors or warnings.

The r37 Polish dictionary corrects consonant voicing in square-bracket and
`²` names, adds short speed-scaled pauses between words in existing compound
character/symbol labels including `u zamknięte`, and fixes malformed existing
symbol phonetics. Composed accent and capital-letter labels also have clear
word boundaries. The chosen symbol vocabulary is preserved. The BOY-style
consonant in numeric 30/40/200, unchanged numeric
300, conventional 50/60/90 reductions, audible `ć` in `sześćset`/600 and the
careful `pierwsz-` pronunciation are retained.
Release r37 changed dictionary data, not application or synthesizer logic.
Themes, language selection and speech-rate modes are unchanged. The existing
nonbreaking-space label remains unreachable at runtime; this update does not
claim that every character is universally spoken. Rare ligatures retain
their existing internal letter-name spelling. Preserved user-imported
dictionaries can still override the bundled dictionary.
Updates retain imported dictionaries according to the existing preservation
setting. Final signed release APKs belong in `installfiles`.

The installed application is labelled `mespeak`, like the 64-bit edition. Its
settings interface follows the system language in Polish and uses English for
every other locale. A checked-by-default setting controls whether the `mespeak`
icon is shown in the launcher; hiding it does not disable the TTS engine or
remove its entry from Android TTS settings.

On first launch, bundled voice data is installed before the settings lists are
built, all languages start selected, and a shortcut opens Android's system TTS
settings. The application includes the complete 104-variant collection from
eSpeak NG 1.52.0, with the `fast` file adapted to classic-eSpeak syntax.

Starting with r28, published APKs are optimized release builds. Their signing
lineage preserves updates from the r27 Android Debug certificate while moving
modern Android devices to the permanent Pates2004 release certificate. Its
SHA-256 fingerprint is
`2928C21E152E9FD245A5F423F0A11BD8FD658C09282684481C82EDF599E9E055`.
Verbose Java and JNI diagnostic logging is disabled in release builds.

Release r29 synchronizes the Polish dictionary with the Windows editions and
keeps hard `z` in the complete *bezinteres-* word family.

Release r30 stabilizes launcher visibility by sharing the same preference
storage between Settings and TTS, and gives Recents a stable settings activity
even when the launcher icon is hidden. The shortcut to Android TTS settings
handles missing or restricted OEM activities, with Accessibility and general
Settings as fallbacks. The existing pitch-range slider is labelled Inflection
(Modulacja in Polish). An inline text field with Speak and Stop buttons previews
the current mespeak settings without changing Android's default engine.

The native core and voice catalog are initialized once per process, so opening
Settings or checking voice data does not reset a running synthesis. In r30,
voice data was unchanged since r29 and kept its then-current marker. Signed APKs
are placed in `installfiles` by `build-release.ps1`, without retaining an
identical signed copy in the build directory.

Release r31 updates the Polish dictionary to keep `ci` in forms such as
*druciana*, *bociana*, *starcia* and *tarcia*. The native speech behavior and
settings are otherwise the same as r30. The changed dictionary increments the
voice-data marker so an upgrade installs the corrected data.
The refresh also retains manually imported dictionaries, including overrides
with the same filename as a bundled dictionary, and migrates imports left in
older credential-protected storage.

Release r32 adds a default-on checkbox in the Android settings to keep imported
dictionaries during voice-data updates. Turning it off leaves current imports
in use until the next data update; that update installs bundled dictionaries
and discards retained import copies. The r32 data marker exercises this policy
when updating from r31. Legacy imports are migrated at most once, including
after Direct Boot if credential storage was initially locked.

Release r33 adds an opt-in setting to ignore speech-rate multipliers requested
by Android, TalkBack and other TTS clients. It defaults to off. The saved
mespeak speed and optional Sonic boost continue to work when enabled. The
voice data is unchanged from r32; both editions use the same signed release
process and keep their previous signing lineage.

This repository is intended for older 32-bit Android devices and builds:

- `armeabi-v7a`
- `x86`

The application identifier is `com.pates2004.mespeak.x32`, allowing it to
coexist with the 64-bit edition on Android systems that support both ABI
families.

## Build

Use JDK 17 and the Android SDK, NDK and CMake versions declared in
`build.gradle`:

Build output, Gradle project cache and CMake staging are centralized under
`D:\work\Workspace\mespeak-x32` in `build`, `.gradle` and `.cxx`.
Generated voice-data resources are included from the central build directory.
The Windows wrapper configures the project-cache path automatically. Drive C:
is used only if drive D: does not exist.

```text
gradlew.bat assembleDebug
```

For an installable development APK, use `gradlew.bat assembleDebug`. For a
locally signed release that preserves the signing lineage from r27, run:

```text
powershell -ExecutionPolicy Bypass -File build-release.ps1
```

The release script reads the private signing material from the sibling
`signing` directory, which must never be committed to this public repository.

## Licensing

The eSpeak synthesizer sources and data are distributed under GPLv3; see
`LICENSE-eSpeak.txt`. Android integration files retain their original Apache
2.0 copyright and license notices.
