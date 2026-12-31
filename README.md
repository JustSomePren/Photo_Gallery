# Galerie (offline)

Jednoduchá galerie pro Pixel 9 Pro (Android 13+). Prohlížení běží úplně offline.
Internet se použije jen k odeslání fronty do Google Fotek. Úpravy a hledání předává Google Fotkám.

## Co umí

- **Mřížka fotek** (výchozí) – fotky po dnech („Dnes“, „Včera“, „Čtvrtek 5. 11.“) uvnitř měsíců;
  v Nastavení jde přepnout jen na měsíce. Kde začíná událost, je barevný řádek
  s jejím názvem, pod fotkami z události barevný proužek a při posouvání plave nahoře datum a událost.
- **Kalendář** – ikonou nahoře; celý měsíc na obrazovce, víkendy vpravo. Klepnutí na den otevře
  jeho fotky, **dlouhý stisk na den založí událost**.
- **Události** – barevná období v kalendáři (třeba „Dovča Praha“). Klepnutím na událost
  uvidíš všechny její fotky.
- **Najít výlety** – *Nastavení → Výlety*, spustí se jen tímto tlačítkem. Podle polohy ve fotkách
  z fotoaparátu najde výlety (i staré): domov je místo s fotkami v nejvíc dnech, souvislé dny dál než
  50 km od něj jsou výlet. Název podle země, doma podle města (např. „Tchaj-wan – říjen 2025“).
  Návrhy potvrdíš a vzniknou z nich události, případně alba v aplikaci (i s fotkami, které jsou už jen v cloudu).
  Domov se počítá pro každý rok zvlášť, takže po přestěhování není staré město „výlet“.
  Názvy: v zahraničí země, s městem, kde vznikla většina fotek („Rome, Itálie – červenec 2025“), nebo dvě
  země („Rakousko a Německo – červenec–srpen 2025“). Na Pixelu 9 a novějších navrhne AI v telefonu
  název **každému** výletu, u známého místa i s ním (např. „Lyžování v Alpách – únor 2025“).
  Je to AI, kterou má Pixel v sobě (Gemini Nano v Androidu), Galerie si žádnou vlastní nestahuje.
  Jen když ji Android v telefonu ještě nemá, nabídne Nastavení tlačítko, které ho o stažení požádá. Vše jen v telefonu;
  polohy se čtou jednou a pamatují, další hledání čte jen nové fotky.
  **Fotky bez polohy** (vypnutá poloha ve fotoaparátu):
  - *Načíst Časovou osu* – export Časové osy Google z telefonu (Timeline.json) doplní fotkám polohu
    podle času pořízení; nejpřesnější, pokud byla Časová osa zapnutá.
  - Časové pásmo ve fotce – pozná cestu do zahraničí („Výlet UTC+8“), pokud ho telefon zapsal.
  - Dny s mnohem víc fotkami než obvykle (i jediný den s aspoň 15 fotkami) – výlet s názvem
    podle data. Na Pixelu 9 a novějších mu název navrhne **AI přímo v telefonu** (Gemini Nano,
    podle 4 fotek z výletu; fotky telefon neopustí). Návrh jde přejmenovat tužkou.

  Počet fotek se bere v potaz vždy: „hodně“ znamená víc než typický týden s fotkami v půlroce
  kolem (asi 3×), takže sedí, i když fotíš málokdy nebo víc než dřív. Výlet podle polohy či pásma se rozšíří o sousední dny s návalem
  fotek bez polohy (den odletu) a klidnější den uprostřed dovolené ji nerozdělí. U návrhu je vidět
  proč, např. „podle polohy · 5× víc fotek než obvykle“.
- **Uvolnit místo** – *Nastavení → Uvolnit místo*. Smaže z telefonu jen fotky a videa, které tahle
  aplikace nahrála do Google Fotek a které tam jsou ověřeně: Google při kontrole potvrdí, že položka
  v účtu je se stejným názvem, a soubor v telefonu má stejnou velikost jako při nahrání. Bez internetu
  se nic nesmaže a oblíbené lze ponechat. Ověřené fotky vidíš v mřížce a sám vybereš, které smazat;
  videa jen ta, která Google už plně zpracoval. Pak potvrdíš v aplikaci (vždy, i se „správou médií“)
  a těsně před smazáním se každá vybraná fotka znovu ověří u Googlu – co neprojde, zůstane.
  Nakonec ještě dialog Androidu (ten se „správou médií“ vynechá). Jinde aplikace nic nemaže. Fotky zálohované
  samotnými Google Fotkami ověřit nejde (Google je jiným aplikacím neukáže) – na ty je Uvolnit místo
  v Google Fotkách. Ověření potřebuje jednou povolit čtení „jen toho, co nahrála tahle aplikace“.
- **Automatické odesílání** – u události zapneš jeden přepínač, vybereš Google účet a album
  (nepovinné). Všechny fotky z těch dní se samy pošlou do Google Fotek do toho alba.
- **Fronta** – vybrané fotky → Poslat → účet. Odešlou se samy na Wi-Fi (např. až budeš doma).
- **Poslat ručně jedním klepnutím** – v *Odesílání* u fronty tlačítka *7 dní*, *Měsíc*, *3 měsíce*, *Vše*
  (v závorce počet neodeslaných). Otevřou fotky z fotoaparátu za to období a **neodeslané jsou už vybrané**;
  klepnutím nějakou odebereš nebo přidáš, pak *Poslat* → účet.
- **Místo** – nahoře v *Odesílání*: kolik v telefonu zabírají fotky a kolik videa, kolik místa je volné,
  a u každého Google účtu kolik je použito z jeho limitu (sdílí ho Fotky, Disk i Gmail). U účtu stačí
  jednou klepnout na *Ukázat místo v účtu* a povolit to (aplikace tím nevidí žádné soubory, jen čísla).
- **Záložka Odesílání** – fronta, události, Google účty a ruční cíle na jednom místě. U fronty je vidět,
  proč zrovna čeká (Wi-Fi, nabíječka, přihlášení), průběh odesílání a fotky po účtech a albech –
  klepnutím na účet je uvidíš všechny a můžeš je z fronty odebrat. U účtu je počet odeslaných fotek.
  V mřížce mají fotky ve frontě v rohu šipku s mráčkem, neodeslatelné přeškrtnutý mráček;
  *Informace* u fotky ukazují, do kterých účtů už odešla.
- **Co je kde** – v rohu fotky: nic = jen v telefonu, mráček s fajfkou = v telefonu i v cloudu,
  mráček = jen v cloudu. *Informace → Uloženo* napíše přesně kde (i který účet).
  **Podržením mráčku nahoře** ve Fotkách vybereš, co ukazovat: telefon a/nebo jednotlivé cloudové účty
  (třeba jen jeden účet, bez ostatních a bez fotek z telefonu). Nad fotkami je pak štítek „Jen: …“,
  klepnutím na něj (nebo na mráček) se zase ukáže vše. Klepnutí na mráček jako dřív přepíná „jen telefon“.
- **Oblíbené** – používá systémové oblíbené, takže je vidí i Google Fotky.
- **Alba** – složky v telefonu (Fotoaparát, Snímky obrazovky…) + vlastní alba. *+* v Albech nejdřív
  nabídne vybrat fotky (klepáním), pak album pojmenuješ – název se sám předvyplní podle události,
  ze které fotky jsou, jinak podle dat. Do hotového alba přidáš fotky ikonou nahoře.
- **Výběr více fotek** – podrž fotku a táhni prstem přes další (u okraje se seznam sám posouvá),
  nebo pak klepáním přidávej. Když už je něco vybrané, stačí táhnout prstem do strany (bez držení).
  Kroužkem u dne či měsíce vybereš celý, ikonou v albu celé album.
- **Poslat do cloudu** – vybrané fotky dá do fronty pro zvolený Google účet (osobní, společný…)
  a album; odešlou se samy do Google Fotek. **Podržením mráčku** jdou rovnou do druhého účtu, bez dialogu.
- **Upravit / Hledat** – otevře Google Fotky.
- **Videa** – spustí se sama po přejetí na ně. Klepnutí ukáže ovládání, dvojí klepnutí vlevo/vpravo
  skočí o 10 s zpět/vpřed, posuvník ukazuje obraz už při tažení, tlačítko ztlumí zvuk.
- **Informace o fotce** – datum, rozlišení, fotoaparát, expozice, poloha (tlačítko „Na mapě“).
- **Přesunout do složky** – mezi složkami v DCIM/ a Pictures/ nebo do nové složky.
- **Velikost dlaždic** – roztažením dvou prstů v mřížce fotky zvětšíš, stažením zmenšíš (1–14 sloupců). Delší roztažení či stažení
  přeskočí víc velikostí najednou.
- **Kalendář fotek** – tři úrovně (tlačítka nahoře nebo roztažení prstů):
  **Rok** (12 malých měsíců, klepnutím na měsíc se přiblíží), **Měsíc** (kalendář, rušné dny
  ukazují 4 fotky) a **Dny** (každý den jeden řádek fotek; velikost jako v galerii, roztažením prstů,
  další fotky dne jsou schované pod „+N“ – klepnutím otevřeš celý den; vpravo rychlé posouvání).
- **Rychlé posouvání** – po posunutí se u pravého okraje objeví táhlo s měsícem.
- **Obnovení** – stáhni seznam dolů.
- **Zavření fotky** – táhni ji prstem dolů nebo nahoru (nebo šipka zpět).
- **Zoom** – dvěma prsty (přiblíží místo mezi prsty) nebo dvojím klepnutím na místo. Přiblížená fotka
  jde posouvat i švihnutím a nezavře se; na kraji ji švihnutí do strany přepne na další.
  Při přiblížení se čte jen viditelná část fotky v plném rozlišení, takže zůstává ostrá až do 10×.
- **Koš** – ikonou koše u vybraných fotek nebo v otevřené fotce. Je to koš Androidu: fotky v něm
  zůstanou 30 dní a v *Alba → Koš* je obnovíš. Pak je Android smaže sám.
- Po zavření fotky zůstaneš na stejném místě v mřížce, otočení telefonu nic nezruší.

### Propojení s Kalendářem

Když je nainstalovaný i **Kalendář** (repozitář Calendar), propojí se samy:

- **Dovolená z Kalendáře** se ukáže jako událost (barevný pruh), v Albech v sekci *Události*
  a sama se posílá do účtu a alba, které jsi vybral v Kalendáři. Měnit se dá jen tam
  (*Otevřít v Kalendáři*), aby obě aplikace ukazovaly totéž.
- **Fotky k ostatním osobním událostem**: den, kde nějaká fotka patří k události z kalendáře,
  má nahoře tečku. Po otevření dne jsou nahoře štítky událostí (např. „Oslava · 12“),
  klepnutím uvidíš jen fotky z té doby (15 min před až 30 min po konci).
- Kalendář si od Galerie bere náhledy fotek, seznam Google účtů a polohu fotek (pokud ji mají).
- Kalendář (v obou aplikacích) i události z Kalendáře berou **jen fotky a videa z fotoaparátu**
  (složka DCIM/Camera) a náhledy z Google Fotek, ne snímky obrazovky, stažené ani přijaté obrázky.
- Fotka dne v kalendáři: přednost má oblíbená, jinak nejostřejší (ostré fotky mají víc dat na pixel).

Změnu v Kalendáři Galerie zachytí hned, jinak při otevření a při odesílání na pozadí.

### Fotky, které už jsou jen v Google Fotkách

Když fotku, kterou Galerie poslala do Google Fotek, z telefonu smažeš přes *Uvolnit místo*,
mřížka, kalendář i Kalendář ji ukazují dál z malého náhledu, s ikonkou mráčku.

- Stahuje se sama, jen na **Wi-Fi** a nad hranicí baterie z nastavení (nebo při nabíjení),
  zhruba dvakrát denně a při otevření aplikace. Pak se ukazuje i offline.
- Funguje s oprávněním, které Galerie dostane při *Uvolnit místo*; jinak není co ukazovat.
- Vypíná se spolu se starými fotkami níže: *Ukazovat v galerii*.

### Celá knihovna z Google Fotek najednou

Náhledy **všech** fotek a videí z Google Fotek, bez ručního vybírání a bez Takeoutu.
Stačí jednou na začátku; nové fotky pak posílá do Google Fotek a ukazuje Galerie sama.

1. *Nastavení → Fotky z Google Fotek → Přihlásit se a načíst knihovnu.*
2. V okně se přihlas ke svému Google účtu (stránka Googlu, heslo Galerie nevidí ani neukládá).
3. Okno se samo zavře a Galerie začne stahovat. Průběh je vidět v Nastavení a v oznámení.
4. Jakmile je celá knihovna načtená, **přihlášení se z telefonu smaže**.

- Jen na **Wi-Fi**, na mobilních datech nikdy.
- Stahuje jen malé náhledy (cca 10–20 kB) fotek, které **nejsou v telefonu**.
- Uloží se jen to, co je opravdu obrázek, a vždy zmenšené. Když náhledy nejdou stáhnout,
  načítání se po pár pokusech zastaví a Nastavení ukáže důvod.
- Příliš velké náhledy ze starší verze aplikace se při spuštění samy zmenší nebo smažou.
- U velké knihovny to trvá déle (desítky tisíc fotek i přes hodinu). Po přerušení naváže samo
  (při otevření aplikace nebo do dne na Wi-Fi); do té doby přihlášení v telefonu zůstává,
  v soukromé části aplikace a mimo zálohu. *Zrušit a smazat přihlášení* ho smaže hned.
- **Mráček nahoře v galerii** jedním klepnutím schová a zase ukáže fotky, které jsou jen
  v Google Fotkách (stejné jako *Ukazovat v galerii* v Nastavení). Podržením vybereš konkrétní účty.
- Galerie si pamatuje, ze kterého účtu náhledy jsou. Načteš-li knihovnu i z druhého účtu (odhlásit,
  přihlásit jiný účet, načíst), náhledy prvního zůstanou. Plnou kvalitu z webu ale dá jen přihlášený účet.
  Náhledy načtené starší verzí dostanou účet při dalším načtení knihovny (do té doby „neznámý účet“).
- *Smazat všechny náhledy* v Nastavení smaže náhledy z telefonu (i načtené fotky a přehraná videa) a zastaví jejich načítání.
- Kdykoli později jde načíst znovu (nové přihlášení): doplní náhledy fotek, které mezitím
  z telefonu zmizely, a odebere náhledy fotek smazaných v Google Fotkách.
- **Neoficiální cesta.** Google aplikacím celou knihovnu oficiálně neukáže, Galerie ji proto čte
  stejně jako web photos.google.com. Po změně na straně Googlu to může přestat fungovat, dokud
  se aplikace neupraví. Jen čte, v Google Fotkách nic nemění ani nemaže.
- Pokud Google v okně přihlášení odmítne, zbývají níže ruční výběr a Takeout.

### Plná kvalita, oblíbené, alba a sdílení fotek z cloudu

*Nastavení → Fotky z Google Fotek → Zůstat přihlášen* (nebo **Plná kvalita** u otevřeného náhledu).
Přihlášení pak v telefonu zůstává; vypnutím přepínače se odhlásíš.

- **Plná kvalita:** otevřený náhled se na Wi-Fi sám nahradí skutečnou fotkou (velikost displeje, takže se
  načte rychle) a na Wi-Fi se dopředu načítají i dvě fotky na každou stranu, takže listování nečeká. Při přiblížení
  se dočte originál. Mimo Wi-Fi ji načte tlačítko *Plná kvalita* (přes mobilní data, jen na požádání).
  Dokud se nenačte, je dole nápis „Jen náhled“. Načtené fotky zůstávají týden v mezipaměti (nejvýš 300 MB).
- **Videa z cloudu** se přehrají přímo v Galerii a hrají hned: přehrávač si načte jen kousek dopředu
  (spustí se po sekundě videa, dopředu drží nejvýš půl minuty), takže přeskočené video se nestahuje celé.
  Na Wi-Fi se spustí samo, mimo Wi-Fi po klepnutí a souhlasu s mobilními daty. Přehraná videa zůstanou
  v telefonu (nejvýš 512 MB, nejdéle nepřehrávaná jdou ven první); **dohrané video se příště přehraje
  bez internetu a bez dotazu na Google**. Funguje u videí z načtení celé knihovny a u videí, která poslala Galerie.
- **Soukromé prohlížení** (*Nastavení → Fotky z Google Fotek*): z cloudu se nic nenačítá samo – plná kvalita
  a videa jen po klepnutí, nic dopředu. Google se tak dozví jen o tom, co sám otevřeš (to, co otevřeš,
  ale vidí vždy – soubor mu musí poslat). Co už je v telefonu, se ukáže bez dotazu.
- Bezpečnost: přihlášení i stažené fotky a videa jsou jen v soukromé části aplikace a nejdou do zálohy;
  spojení jen přes HTTPS (bez přesměrování na nešifrované); přihlašovací cookies Google Fotek se posílají
  jen adresám, ke kterým patří, a videa poslaná Galerií se stahují bez nich, jen s přístupem k účtu.
- **Na Instagram:** *⋮ → Na Instagram* (u otevřené fotky i u výběru více fotek, max 20). Fotky z cloudu
  se samy stáhnou v plné kvalitě – **není potřeba je nejdřív stahovat do telefonu**. Fotky se připraví
  na šířku 1080 px ve vysoké kvalitě: tuhle šířku Instagram nechá, jak je; větší fotky si zmenšuje sám
  a hůř (tak to uvádí nápověda Instagramu citovaná v návodech z roku 2026; ověřeno v prosinci 2026). Bez polohy z GPS. Pak vybereš, kam v Instagramu
  (příspěvek, příběh, zprávy – jak je Instagram nabízí). Videa jdou beze změny.
  Funguje i pro fotky z telefonu a pro fotky, které Galerie sama poslala a pak uvolnila (přes Google účet).
- **Sdílení:** *⋮ → Sdílet v plné kvalitě* (nebo výběr více fotek → Sdílet) stáhne fotku či video
  tak, jak byly nahrány, a otevře sdílení Androidu – třeba Instagram → Příběh. Mimo Wi-Fi se nejdřív zeptá.
- **Stažení do telefonu:** *⋮ → Stáhnout v plné kvalitě* (i u výběru více fotek) uloží originál zpět do
  Fotoaparátu se stejným názvem a datem; náhled pak nahradí skutečná fotka (i v albech). Mimo Wi-Fi
  se zeptá, jestli stahovat přes mobilní data. Události ji do cloudu znovu neposílají.
- **Oblíbené:** srdíčko funguje i u náhledů. Pamatuje si ho Galerie, do Google Fotek se nezapisuje.
  Při načtení knihovny se převezmou oblíbené z Google Fotek; co tam později změníš, se promítne
  při dalším načtení, srdíčka změněná v Galerii zůstanou.
- **Alba:** náhledy jdou vybrat (podržením) a přidat do alba stejně jako fotky z telefonu.
  Fotka v albu zůstane i poté, co ji z telefonu uvolníš a zbude jen náhled.
- Knihovna se s přihlášením načítá **denně na Wi-Fi**, takže přibývají i nové fotky.
- Plná kvalita a sdílení fungují u náhledů z načtení celé knihovny, ne z ručního výběru a Takeoutu.

### Staré fotky z Google Fotek

*Nastavení → Fotky z Google Fotek → Načíst z účtu.* Otevře se výběr v Google Fotkách
(Google dovolí najednou max **2 000** fotek a aplikaci nepustí do celé knihovny sám).

1. Vyber fotky (nejrychleji podržet první a táhnout) → *Hotovo*.
2. Aplikace stáhne malé náhledy (cca 10–20 kB na fotku) a výběr **otevře znovu sám**.
   V Nastavení vidíš, od kterého data pokračovat do minulosti.
3. Už stažené fotky můžeš vybrat znovu, přeskočí se. Když kolo nic nového nepřinese,
   načítání skončí (nebo *Ukončit načítání*).

- Jen přes **Wi-Fi**, na mobilních datech se nic nestáhne.
- Náhledy jsou pak vidět i offline v mřížce a kalendáři, s ikonou mráčku. Fotky, které máš
  i v telefonu, se neukážou dvakrát.
- Náhledy nejdou vybrat, poslat ani smazat. Plnou kvalitu otevřeš v Google Fotkách.
- Vypnout zobrazení: *Ukazovat v galerii*.

### Moje alba

Alba si pamatují fotky podle jména souboru a data, takže přežijí i přesun fotky i nový telefon (viz Záloha).

## Podpisový klíč (jednou, před první instalací)

Klíč není v repozitáři (je veřejný). Obě aplikace, Kalendář i Galerie, mají **stejný** klíč,
díky tomu se navzájem poznají a nová verze se vždy nainstaluje přes starou.

1. Na GitHubu otevři repozitář → **Settings** → **Secrets and variables** → **Actions**.
2. **New repository secret**, název `SIGNING_KEY`, hodnota = celý obsah souboru `SIGNING_KEY.txt`.
3. **New repository secret**, název `SIGNING_KEY_PASSWORD`, hodnota = obsah `SIGNING_KEY_PASSWORD.txt`.
4. Totéž udělej v druhém repozitáři (Calendar i Photo_Gallery).
5. V **Actions** spusť znovu poslední běh **Build APK** (bez klíče skončí chybou „Chybí secret SIGNING_KEY“).
   Hotové APK se objeví v **Releases** pod odkazem z části Instalace.

Soubor `podpisovy-klic.p12` a heslo si **schovej** (správce hesel nebo soukromý Disk).
Bez nich nepůjde vydat novou verzi, která se nainstaluje přes starou, a Google záloha se nevrátí.
Do repozitáře je nikdy nedávej.

Vlastní sestavení s tímto klíčem: nastav proměnné `SIGNING_KEY_FILE` (cesta k `.p12`) a `SIGNING_KEY_PASSWORD`.
Bez nich se APK podepíše vývojovým klíčem počítače a přes verzi z GitHubu se nenainstaluje.

## Záloha a nová instalace

Alba, události, Google účty, ruční cíle, fronta, nastavení i **seznam už odeslaných fotek**
se samy zálohují do Google účtu a po nové instalaci se vrátí. Díky seznamu odeslaných se nic
nepošle do Google Fotek podruhé.

- Telefon musí mít zapnuté *Nastavení → Google → Zálohování*.
- Záloha běží zhruba jednou denně (v noci při nabíjení na Wi-Fi), dnešní změny v ní ještě být nemusí.
- Funguje jen se stejným podpisovým klíčem (viz výše).

Před odinstalací pro jistotu: *Nastavení → Záloha → Uložit zálohu do souboru*, po instalaci
*Načíst zálohu ze souboru* (aplikace se pak sama spustí znovu). Načíst jde i starší soubor jen s alby.
Fotky samotné se neodinstalují, jsou v telefonu.

## Instalace na telefon (krok za krokem)

1. V telefonu otevři odkaz https://github.com/JustSomePren/Photo_Gallery/releases/download/nejnovejsi/galerie.apk
2. Stažený soubor otevři (v oznámení o stažení) a klepni na **Instalovat**.
3. Povol instalaci z neznámých zdrojů, když se telefon zeptá (jen poprvé).
4. Při prvním spuštění povol přístup k fotkám a videím.

Odkaz vede vždy na nejnovější verzi.

Nová verze se nainstaluje přes starou, alba a nastavení zůstanou (APK je vždy podepsané stejným klíčem, viz Podpisový klíč).

Sestavení na počítači: `./gradlew assembleRelease` (potřebuje Android SDK).

Testy: `./gradlew testDebugUnitTest`. Kromě logiky vykreslí i obrazovky aplikace s ukázkovými
fotkami do `app/build/outputs/roborazzi/` (na GitHubu jako artefakt **obrazovky**).

## Baterie

Úsporný režim se zapne sám, když baterie klesne pod nastavenou hranici (výchozí **70 %**)
a telefon se nenabíjí, nebo když je zapnutý systémový spořič. Pak:

- černé pozadí (OLED displej černé pixely nesvítí),
- displej 60 Hz místo 120 Hz,
- menší náhledy a nenačítají se sousední fotky dopředu,
- nové fotky se nenačítají průběžně, ale až při dalším otevření aplikace.

Aplikace nemá vlastní indexaci – čte to, co už Android zaindexoval. Jediná práce na pozadí
je příprava náhledů a ta běží **jen při nabíjení** (dá se vypnout v Nastavení).

### Google Fotky na pozadí

Galerie nemůže Google Fotky ovládat. Ručně ale jde:

1. *Nastavení → Omezit Google Fotky na pozadí* → **Baterie → Omezeno**.
   Fotky pak zálohují hlavně, když je otevřeš.
2. Nebo v Google Fotkách zálohu na výletě dočasně vypni.

Volbu „zálohovat jen při nabíjení“ Google Fotky odstranily v roce 2017. Podle rozboru
aplikace (Android Authority) se možná vrátí, ale nepodařilo se mi ověřit, že už ji nabízí.

## Automatické odesílání – nastavení (jednou, asi 10 minut)

Google vyžaduje, aby si aplikaci, která nahrává do Google Fotek, zaregistroval její majitel.

1. Otevři [console.cloud.google.com](https://console.cloud.google.com) a vytvoř nový projekt (např. „Galerie“).
2. *APIs & Services → Library* → vyhledej **Photos Library API** → **Enable**.
   Pro načtení starých fotek z cloudu povol stejně i **Photos Picker API**
   a pro zobrazení místa v účtu (*Odesílání → Místo*) i **Google Drive API**.
3. *APIs & Services → OAuth consent screen* (Google Auth Platform):
   typ **External**, vyplň název a svůj e-mail, ulož.
4. V části **Audience / Test users** přidej **všechny účty**, do kterých chceš posílat
   (osobní i společný, např. SharedXXO).
5. *Credentials → Create credentials → OAuth client ID* → typ **Android**:
   - Package name: `com.justsomepren.gallery`
   - SHA-1: `BF:C5:D1:98:01:55:77:D6:95:C5:7C:89:7E:39:10:0A:46:07:29:DE`
6. V aplikaci: *Odesílání → Google účty → +* → vyber účet → potvrď.
   Google se zeptá na dvě oprávnění: **nahrávat do Google Fotek** a **číst fotky, které nahrála
   tahle aplikace** (kvůli fotkám, které už jsou jen v cloudu).

Když se přihlášení nepovede, Odesílání napíše proč. Nejčastěji:

- „Google tuhle aplikaci nezná“: v kroku 5 nesedí balíček nebo SHA-1.
- „Google přihlášení odmítl“: účet chybí v testovacích uživatelích (krok 4).

**Přihlášení jednou za týden:** projekt v testovacím režimu (*Audience → Testing*) má přihlášení
platné 7 dní, pak se v Odesílání u účtu objeví „Přihlásit“. Jde to obejít přepnutím na
*Audience → Publish app* (In production). Google pak při přihlášení ukáže varování „aplikace není
ověřená“ (*Advanced → Go to …* jej přeskočí) a přihlášení vydrží. Neověřená aplikace smí mít
nejvýš 100 uživatelů, pro sebe a rodinu to stačí. Ověřeno v listopadu 2026; Google tato pravidla
občas mění, a pokud by po přepnutí přihlášení stejně vypršelo, pomůže vytvořit v kroku 5 nového klienta.

### Společné fotky v Braincell

Když je v telefonu i **Braincell** (verze 4.5 a novější) s připojeným Google Diskem, jde do něj posílat stejně jako do účtu:

1. *Odesílání → Účty → Přidat Braincell (společné fotky)*.
2. Pak ho vyber při posílání, u události, nebo u *Nové fotky z fotoaparátu*. Album bude v Braincell složka.

- Galerie fotku předá aplikaci Braincell ve stejném telefonu. Ta ji zašifruje, uloží na společný Google Disk a ukáže oběma.
- Soubory jsou na Disku zašifrované a klíč má jen Braincell. Obě aplikace si navzájem ověří podpis, jiná aplikace fotky předat ani převzít nemůže.
- Fotky jdou v plné kvalitě, pro Wi-Fi a baterii platí stejná pravidla jako u Google Fotek.
- *Uvolnit místo* se fotek poslaných jen do Braincell netýká, v telefonu zůstanou.

**Braincell si umí půjčit přihlášení od Galerie** (Braincell 4.11 a novější), nemusí se pak registrovat v Google Cloud.
V Braincell: *Soubory → Připojit účet z Galerie*. Galerie mu po ověření podpisu dá přístup na hodinu a jen k souborům,
které na Disk uložily tyhle dvě aplikace. K Google Fotkám ani poště účtu se tím nedostane.
V projektu Google Cloud musí být zapnuté **Google Drive API** (poznáš to tak, že *Odesílání → Místo* ukazuje místo v účtu).

### Jak se odesílá

- Jen na **Wi-Fi** (mobilní data jde zapnout v Odesílání).
- Pod hranicí baterie (výchozí 70 %) **jen při nabíjení**.
- Tlačítko **Odeslat hned** pošle frontu okamžitě i přes data a bez ohledu na baterii.
- Každá fotka se do stejného účtu pošle jen jednou.
- Do cloudu jdou **jen fotky a videa z fotoaparátu** (složka `DCIM/Camera`). Snímky obrazovky,
  stažené obrázky ani fotky z chatů se nepošlou nikdy, ani když je vybereš ručně.
  Obecné „Sdílet“ (např. do WhatsAppu) toto omezení nemá.
- Album se v Google Fotkách vytvoří samo. Aplikace smí přidávat jen do alb, která sama vytvořila.

## Ruční odesílání přes aplikace

Hlavní cesta je fronta do Google Fotek (výběr účtu i alba přímo v aplikaci).
Ruční cíle jsou navíc: otevřou jinou aplikaci s vybranými fotkami. Google Fotky takto nahrají
do účtu, který je v nich právě aktivní.

Pokud chceš potvrzovat oblíbené bez dialogu, povol *Nastavení → Oblíbené bez potvrzování*.

## Data třetích stran

Názvy měst a zemí pro hledání výletů: [GeoNames](https://www.geonames.org/) (cities15000),
licence [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
