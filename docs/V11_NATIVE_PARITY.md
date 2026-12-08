# DJ88 Edit Theme V11 — portare nativă, etapa 1
Creator: Baicher Ionuț Daniel
Referință unică: DJ88-EditTheme-Adaptive-V11-NativeAppPanel.html, Git blob 1c2079aba2b1f9b019a7c8a1f43bc0e0be018ff6.
Base launcher: feature/bid-10022-integration (275baf46c5ea6a14a125880c148564369341b16d).

Această ramură nu reprezintă un APK final și nu pretinde paritate 1:1.
- Fațada WebP originală 2048 × 1152, fără recodare, extrasă numai la build.
- Activity Android nativă separată în același APK; acces prin meniul emblemei BID. Referința HTML nu este introdusă în assets.
- Hotspoturi și săgeți derivate din coordonatele V11; catalogul de bază este extras exact.
- Inventarul catalogului poate fi inspectat, dar widgeturile și opțiunile neimplementate nu sunt simulate.
- Restant: previzualizări și toate variantele, meniuri/proprietăți, straturi, containere, gesturi, pagini, Undo/Redo, salvare, GPS, aplicații instalate/Smart Container, comparații pixel și teste QF001. Panourile native nu sunt încă validate vizual.
- Build LabSafe, nu înlocuiește HOME. Nu se modifică main sau sursa de referință.

## Etapa 3 — Diamond
- 38 modele și 76 straturi PNG originale extrase din d1924Assets, verificare SHA-256 în APK.
- Selector de categorii și carusel orizontal; desenează nativ Glass și Rim cu opacitate implicită 72% și 100%.
- Adăugare container Diamond, geometrie proporțională, reglaje Glass/Rim și istoric.
- Limitări: integrarea Diamond ca strat într-un grup existent, colțurile individuale, miniaturile celorlalte widgeturi și restul proprietăților nu sunt portate. Panourile nu sunt validate pixel cu pixel.

## Etapa 4 — straturi și grupuri
Model nativ box/groups/active/layers, migrare din schema anterioară, adăugare/înlocuire Text liber și container standard, ștergere, reordonare, grupuri și proprietăți text/geometrie/opacitate/font. Filmstrip inferior de grupuri. Evenimentele, acțiunile, celelalte tipuri de strat și paritatea vizuală rămân nevalidate. Nu este produs final.

## Etapa 5 — resurse, culori și fundaluri
104 resurse originale (61 previzualizări, 6 fundaluri, 37 CLP11) extrase fără recodare, verificare SHA-256 în APK. Miniaturi unde există potrivire exactă tip/variantă. Fundaluri statice selectabile, paletă cu hue/alpha/light, fundaluri de container None/Solid/Soft/Round. Limitări: SVG conservat, fără renderer SVG; Live Wallpaper/Gallery neportate; accentul este stocat dar nu aplicat integral. Panourile și toolbar-ul peste fundalurile alternative sunt provizorii, fără validare pixel 1:1.

## Etapa 6 — aplicații și acțiuni
Listă Android reală cu pictograme/căutare, asociere componentă lansabilă, Smart Container cu URL YouTube validat, mod editare/interactiv, lansare externă explicită în staționare, acțiuni Screensaver/Battery statistics/Your application, condiții zi/noapte din UI mode. Nu încorporează aplicații externe ori video în container. Stop/move/song/weather/notification și Player used/Shortcut nu sunt conectate; nu se simulează. Nu este paritate V11.

## Etapa 7 — instrumente native
170 pictograme CLP9, 166 referințe layout, 42 cadre CLP12 conservate și verificate la compilare; SVG original plus raster derivat unde conversia reușește. Ceasuri, dată, viteză, cadrane, altitudine și busolă native. GPS foreground cu aceleași filtre ca BidGpsSpeed, fără traseu stocat; lipsa fixului nu este zero. Tema 2 este folosită provizoriu pentru cadrane; selectorul celor 3 teme, geometria grafică exactă, unități și teste hardware rămân restante.

## Etapa 8A + 8B — transfer cumulativ
Patru module Java pure și trei adaptoare Android candidate, plus cele două suite JVM. Testate local din sursele originale: 23 + 33 = 56 PASS. Integrarea în editor, înregistrarea serviciului media și compilarea Android sunt restante. Workflow V11 exclusiv manual; fiecare lot se salvează printr-un singur commit. Fără declanșare push. Creator: Baicher Ionuț Daniel.

## Lot 9A — carusel inferior comun (cerință creator)
Toate cele 10 categorii și toate tipurile V11 apar în caruselul inferior, cu aceleași carduri, dimensiuni, scroll și comportament ca Diamond. Catalogul lateral rămâne pentru categorii; selecția ultimei categorii se păstrează în sesiune. Miniaturile V11 sunt reutilizate unde există; pentru variante fără miniatură originală se arată un renderer nativ disponibil sau o etichetă explicită. Widgeturile încă neportate rămân neactive. Tema grafică 2, ca în etapa 7, până la selectorul complet. Fără compilare automată. Paritatea vizuală și funcționarea pe dispozitiv nu sunt validate.

## Lot 9B — trei teme grafice
Selector Home Screen theme / Theme One, Two, Three, confirmare, salvare și Undo. Număr de modele derivat din counts[state.theme-1]: 72/74/74 declarate, 75/77/77 carduri de bază cu fallback-ul V11 pentru cele trei tipuri fără variante. Cadranele utilizează tema activă, previzualizările folosesc referințele originale CLP9 unde există, altfel miniatura existentă. Test de contract al catalogului original (Python, fără SDK). Limitări: caruselul Design element are suplimente speciale în V11 încă neportate, compozițiile grafice și widgeturile inactive rămân incomplete; nici paritatea pixel, nici compilarea Android nu sunt validate. Compilarea automată rămâne dezactivată.

## Lot 10 — conectare module 8B
Editorul utilizează V11AndroidMedia, V11AndroidSystem și V11TripMetrics. 21 tipuri suplimentare de widgeturi activate în catalog: 11 media, 6 statistici GPS de sesiune, 4 sistem. Polling numai în foreground; comenzi la tap în preview, seek prin fracție, selector player și acces media explicit. Date GPS lipsă nu sunt simulate, traseul nu este stocat. Evenimente GPS stop/move și schimbare melodie conectate. Interfața Audio Player completă, stilurile originale de progres, control direct luminozitate/WiFi/Bluetooth, egalizator, vizualizator, CPU, statistici accelerație și validarea Android rămân restante. Setările sistemului se deschid prin intenții publice. Compilarea rămâne manuală.

## Lot 11A — forme avansate și elemente decorative
Portare a celor 10 preseturi bid19, colțuri eliptice individuale cu normalizarea suprapunerilor CSS, gradient, culori, opacități, contur, decupare, umbră aproximativă și previzualizare. Formă, linii și bare decorative V11; culoare individuală și mânere circulare fine, fără contur permanent. Test JVM adăugat pentru geometrie. Import imagine în formă, forme Diamond parametrice, animații reale, editorul complet al straturilor și verificarea vizuală rămân incomplete. Nicio compilare automată.

## Lot 11C — fundație adaptivă, claritate și criterii Ultra Realistic
Prioritate QF001 1280×720; spațiu de proiectare 16:9 scalat uniform pentru fațadă, Canvas și hit targets, fără FIT_XY. Panouri/carusel recalculabile, controale compacte pe ecrane înguste, orientarea respectă sistemul. Launcherul păstrează scena proporțională și recalculează la redimensionare/rotație. Sursele grafice rămân intacte; decodare integrală ARGB_8888 fără downsample fix 1/2, Diamond păstrează raportul imaginii. Test Java al geometriei rulat local: 87 PASS (12 dimensiuni). Pe alte rapoarte se folosește un spațiu proporțional cu zone libere; reflow complet al launcherului, verificarea consumului de memorie la decodare integrală, separarea toolbarului din artwork, randarea procedurală realistă, testele de cadre/pixeli, integrarea importului 11B și compilarea Android sunt restante. Nu se promite zero pierdere de detaliu când ecranul are mai puțini pixeli decât sursa. Criteriul final: aspect realist al tuturor materialelor și efectelor, fidelitate V11 și claritate maximă pe orice rezoluție, validate în dispozitiv. Workflow manual neschimbat.

## Lot 11D — recuperare parțială lot 11B: import imagini originale și schimbare model Diamond
Import local prin selector Android, PNG/JPEG/GIF/WebP/BMP, fișiere păstrate byte-for-byte, deduplicare SHA-256, decodare integrală ARGB_8888, fit contain/cover fără întindere. Limită provizorie 20 MB și 8 MP pentru memorie QF001; GIF/WebP animate sunt afișate static momentan. Diamond poate fi adăugat sau înlocuit în strat fără schimbarea geometriei și, pentru Diamond existent, păstrează Glass/Rim. Importurile nu sunt șterse automat pentru Undo/Redo. Animații reale, randarea procedurală Diamond, export importuri și verificarea pe Android rămân restante. Acest lot nu a fost compilat sau testat pe dispozitiv. Workflow manual neschimbat.

## Lot 11E — materiale BID și animații originale
Fișierul HTML de referință a fost verificat local SHA-256 a592b92caa0ffa2e47de2cb6e73ddfe875ac5945586343ed6153b8bb7ab900f9; trei WebP animate identificate: livefrog, livesnow, designfrog_anim. Playback nativ API 28+ al originalelor, fallback static, oprire în background și pentru resursele neafișate; carduri decorative în carusel, două fundaluri animate. Materiale opționale sticlă fumurie, titan negru, metal polisat, intensitate reflexii și opacitate; shader 2D procedural la rezoluția ecranului, nu PBR sau certificare fotorealism. Diamond și fațada originale nealterate. Imagini animate importate de utilizator și Android Live Wallpaper de sistem rămân restante. Nu s-au rulat compilare sau teste Android; verificare vizuală și performanță QF001 restante. Workflow manual neschimbat.

## Lot 11F — cache grafic comun și reflexii
Cache per editor pentru resurse originale, instrumente și imagini importate; buget 4–48 MiB, aproximativ 1/6 heap, în loc de trei bugete 16+20+32 MiB. Chei comune pe fișier, fără duplicate preview/full în cache, fără reducere rezoluție, eliberare la presiune memorie, fără recycle al bitmapurilor încă utilizate. Indexul CLP11 este citit o singură dată. Straturile opace nu mai alocă suprafețe intermediare saveLayerAlpha. Aproximarea Schlick/Fresnel influențează reflexia marginală a materialelor opționale. Test JVM efectiv local: 11/11 PASS pentru buget și Fresnel; nu este test Android sau validare vizuală. Limitele cache-ului nu reprezintă memoria totală: bitmapurile încă referite de UI, animațiile și GPU au cost separat. Nu se certifică PBR/fotorealism. QF001, FPS, memorie reală și aspect pixel-cu-pixel restante. Workflow manual neschimbat.

## Lot 11G — iluminare adaptivă a materialelor opționale
Reglaje persistente în forma containerului: rugozitate, direcția luminii, relief și reflexii. Direcția gradientelor și a reflexiei, lățimea/intensitatea highlight-ului, marginea Fresnel și umbra stratificată sunt calculate la dimensiunea formei. Materialele rămân aproximări 2D, nu ray tracing sau PBR complet. Nu se modifică fațada, texturile Diamond sau imaginile originale. Test Java efectuat local pentru funcțiile V11Lighting: 14/14 PASS. Randarea Android, umbrele, fidelitatea vizuală și costul GPU nu au fost validate. Workflow manual neschimbat.

## Lot 11H — BRDF experimental GGX/Smith/Schlick
Calcul scalar direct-light în RGB liniar cu transfer sRGB exact, distribuție GGX, mascare Smith, Fresnel Schlick și componentă difuză pentru dielectric. Gradient nativ cu 65 eșantioane, opțional per container și dezactivat implicit, fără schimbarea texturilor originale. Test Java executat local: 1477/1477 verificări, inclusiv 256 round-trip sRGB și stabilitate numerică. Integrarea Android nu a fost compilată. Limitări: gradient 2D cu normale aproximative, fără iluminare ambientală fizică, refracție, texturi de normale, tone mapping HDR sau randare PBR completă; vârfurile radiance sunt limitate la gama afișabilă. Costul GPU/CPU și realismul vizual nu sunt validate pe QF001. Compilarea automată rămâne dezactivată.

## Lot 11I — optică experimentală și reutilizare LUT
Model dielectric Fresnel nepolarizat, reflexie internă totală, transmisie Beer–Lambert, iluminare ambientală scalară și expunere -4…+4 EV cu tone mapping Reinhard, conversie sRGB. Modelul GGX opțional primește controale de ambient, expunere, indice optic, absorbție și grosime. Cache LRU de maximum 64 gradiente cu 65 culori; reține tabelele, nu rasterizează originalele. Test local Java V11OpticsTest: 1222/1222 PASS. Limitări: transmisie aproximată prin alfa, nu refracție spațială a fundalului; ambient scalar, nu IBL; tone mapping către SDR, nu afișaj HDR validat; reflexiile suplimentare 2D și costul GPU/CPU rămân de evaluat. Compilarea și testele Android nu au fost executate. Workflow manual neschimbat.

## Lot 11J — eșantionare fundal și microtexturi
Opt-in per container: lentilă afină pentru sticlă (magnificare până la 1,18× și offset maximum 12 px), reflexie oglindită din bitmapul wallpaperului static, microtextură metalică procedurală cu perioadă 2–8 px. BitmapShader reutilizează textura originală; fără captură framebuffer sau copii raster; fațada este obținută prin cache comun. Test local JVM V11BackdropMathTest: 1524/1524 PASS (git blob math f5fb66b87c7e51f02eaf34d18248ff9b15488d2b, test e257ee2b9e6d821a95bc45a46c4a2b7016ca084c). Limitări: aproximație optică afină a fundalului static, nu refracție fizică spațială, nu reflectă celelalte widgeturi sau fundalul animat și nu este IBL fizic. Microtextura este shader 2D; costul real GPU, claritatea vizuală și APK nevalidate. Efectul de fundal se vede după aplicarea formei, nu în miniatura izolată. Nicio compilare automată.

## Lot 11K — optimizare alocări, carusel și diagnostic cadre
Caruselul încarcă imaginile în onDraw, nu toate bitmapurile la construirea cardurilor; preview-urile nu mai țin bitmapuri prin ImageView. Păstrează decodarea integrală, filtrarea și aspectul proporțional. Reutilizare Paint pentru decor, imagini importate și asseturi; omiterea containerelor/straturilor complet în afara ecranului. Actualizarea copertei nu mai repetă interogarea la fiecare secundă dacă piesa nu s-a schimbat (o copertă apărută ulterior pentru aceeași piesă poate necesita schimbarea piesei/selectorului). Diagnostic Android FrameMetrics API24+ cu mediană/P95, buget de refresh și rapoarte pierdute, fără a interpreta durata ca FPS continuu. Nicio măsurătoare efectivă, compilare APK sau test hardware în acest lot; optimizările sunt modificări de cod, nu benchmark confirmat. Workflow manual neschimbat.

## Lot 11L — audit cumulativ și remedieri
Validarea salvărilor verifică și grupurile/straturile, geometria și alfa; salvarea identică nu distruge backupul anterior, paleta parțială primește valori implicite și limite. În preview, grupurile cu eveniment sunt active doar când condiția este îndeplinită; altfel se alege un grup implicit sau niciun strat. Straturile invizibile nu declanșează acțiuni. GPS expiră față de timestampul măsurătorii (max. 4 s), inclusiv la randare; nu repetă invalidări fără fix. Oprirea editorului invalidează fixul. Media: ambele evenimente play/pause trimise, coperta furnizată de player nu mai este micșorată arbitrar la 512 px, retry limitat când metadatele sosesc târziu. Verificarea numelor de metode Activity→Canvas/Instruments nu a indicat lipsuri; este control textual, nu compilare. Nu s-au rulat teste Android sau măsurători în acest lot. Compilarea rămâne manuală.
