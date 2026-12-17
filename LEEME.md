# Dark Realm – Reinos Oscuros (Forge 1.20.1) · v1.1.0

## Cómo compilar en GitHub (sin instalar nada)
1. Sube **todo** el contenido de esta carpeta a tu repositorio (incluidas las carpetas ocultas `.github` y `gradle`, y los archivos `gradlew`, `gradlew.bat`).
   - El error de antes ("falta algo") era porque faltaba el **Gradle Wrapper** (`gradlew` + `gradle/wrapper/gradle-wrapper.jar`). Ahora viene incluido.
2. Ve a la pestaña **Actions** → "Compilar DarkRealm" → se ejecuta solo en cada push (o pulsa *Run workflow*).
3. Al terminar, descarga el artefacto **DarkRealm-mod**: dentro está `darkrealm-1.20.1-1.1.0.jar`. Ponlo en la carpeta `mods`.

## Compilar en tu PC
IntelliJ IDEA (Java 17) → abrir la carpeta → esperar a Gradle → tarea `build`. O en terminal: `./gradlew build` (Windows: `gradlew.bat build`). El jar queda en `build/libs/`.

## Novedades de la 1.1.0
**Mago Errante – encargos.** Agáchate + clic derecho sobre él para pedir un encargo (matar X monstruos, traerle objetos especiales o encontrar lugares legendarios). Botones en el chat: *[Aceptar] [Otro encargo] [Abandonar]*. Cuando lo cumplas, haz clic derecho normal sobre cualquier Mago Errante para cobrar: diamantes, libros (Reparación, Protección IV…), tótems, manzanas doradas, netherite y más según la dificultad.

**Diálogos por momento del día.** Cada rol (rey, reina, princesa, príncipe, caballero, mago) tiene frases propias al amanecer, de día y de noche, más frases de luna de sangre y **rumores** (el Castillo de Hielo y su Rey congelado, el dragón carmesí, los magos esqueleto…). Cuando dos NPCs charlan cerca de ti, a veces escuchas sus murmullos.

**Misión de la princesa.** A veces te pide una flor azul. Haz clic derecho sobre ella con una **Orquídea azul o un Aciano** en la mano: la sostiene, te dice algo profundo y te entrega una **carta escrita** (libro), además de la bendición del Héroe de la Aldea.

**IA y rutinas.** De día pasean lejos de su hogar, al amanecer se reúnen, de noche vuelven a casa. Charlan entre ellos, huyen de monstruos y, muy de vez en cuando, un NPC camina hasta ti para **saludarte o criticarte** (tu armadura, tu olor a carne podrida, tu espada desenvainada…). Si atacas a la realeza, los caballeros acuden.

**Memoria.** El mundo recuerda: a quién salvaste de un monstruo, los encargos cumplidos y **abandonados**, las flores entregadas, las invasiones repelidas, los jefes derrotados y los lugares legendarios descubiertos. Los NPCs lo mencionan. Mira lo que se recuerda de ti con `/darkrealm reputacion`.

**El Rey Helado.** Duerme en su trono en las **Ruinas del Castillo de Hielo** (biomas nevados). Al acercarte despierta, pronuncia un diálogo épico y, con círculos mágicos de hielo estilo anime, invoca **Zombis Congelados**. Ataques: esquirlas de hielo, golpe glacial, ventisca y fase de furia al 50 %. Suelta el **Corazón del Rey Helado**. Todo el servidor se entera de tu hazaña.

**Más estructuras (más raras, como las aldeas):** Castillo del Reino, Castillo Fronterizo, Fortaleza del Caballero Caído, Ruinas del Castillo de Hielo, Fuerte en Ruinas, Atalaya del Reino, Capilla Profanada y Torre del Mago. Al entrar por primera vez aparece su nombre en pantalla.

**Luna de sangre mejorada.** Horizonte rojo brillante, luna enorme con halo pulsante, niebla carmesí, esporas rojas y ceniza cayendo, viñeta roja en pantalla. **50 %** de que un **dragón carmesí** cruce el cielo rugiendo y se aleje hacia el horizonte.

**Invasiones.** Si estás en un reino o una aldea puede llegar una invasión de **magos esqueleto**, esqueletos oscuros, caballeros oscuros y un mago maligno: 3 oleadas que salen de portales de sombras, con barra de progreso. Si ganas: recompensa y los habitantes lo recordarán.

**Skins variadas.** Se usan todas las de `NpcsSkins`: 2 princesas, 2 caballeros reales, 3 caballeros oscuros (incluido el Caballero Caído), 4 magos oscuros, esqueletos, mago esqueleto, Rey Helado y Zombi Congelado (con brazos finos donde la skin lo necesita).

## Comandos
- `/darkrealm mision aceptar | otra | abandonar | estado` (los botones del chat los usan)
- `/darkrealm reputacion`
- `/darkrealm invasion` y `/darkrealm dragon` (op, para probar)
- `/bloodmoon start | stop | dragon` (op)

## Ajustes rápidos
- Luna de sangre / dragón: `BloodMoonHandler.java` (`CHANCE_PER_NIGHT`, `SKY_DRAGON_CHANCE`).
- Frecuencia de estructuras: `data/darkrealm/worldgen/structure_set/*.json` (o `tools/generar_datos.py`).
- Encargos y recompensas: `quest/Quests.java`.
- Textos: `tools/generar_lang.py` (genera `es_es.json`, `en_us.json` y `npc/Lines.java`).
- Estructuras nuevas: `tools/generar_estructuras_v2.py` (requiere `pip install nbtlib`).
