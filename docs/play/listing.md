# Play Store listing — JustChill

**This is a draft for the first release after 2.7.0, not a description of 2.7.0 or of any version
published today.** GitHub Pages serves this file too, at
https://emm3000.github.io/Just-Chill/play/listing, so it can be read before that release exists.

The text to paste in Play Console is in Spanish and addressed as tú; everything around it is for us.

It describes the `prod` flavor of `trunk` after `v2.7.0`: Inicio, the monthly limit, Repartir and
the debts the user owes are not in `v2.7.0`. Paste it with the release that carries them, never
before. The app has no account, and in `prod` the cloud copy is off (`SNAPSHOT_BACKUP_ENABLED`,
`androidApp/build.gradle.kts`), so no text here and no picture speaks of either. The copy that Android
makes in the person's own Google account is another thing (ADR 033): it is not in `v2.7.0` either, and
the text names it.

## Name (30 characters at most)

```
JustChill: anota tus gastos
```

## Short description (80 characters at most)

```
Anota lo que gastas y relájate. Mira cómo va tu mes, en soles y sin cuenta.
```

## Full description (4,000 characters at most)

```
Anota lo que gastas y relájate.

JustChill sirve para anotar tus gastos e ingresos en soles y saber cómo va tu mes. Escribes cuánto fue, tocas en qué, y listo.

Anotar es rápido
• Escribe el monto y toca la categoría: con ese toque queda guardado.
• Empiezas con «Efectivo» y quince categorías ya puestas, así que no hay nada que configurar. Después agregas las tuyas.
• ¿Te equivocaste al anotar? Toca Deshacer y corrige.

Mira cómo va tu mes
• Inicio te dice cuánto llevas gastado y lo compara con el mes anterior.
• Si quieres, ponle un límite al mes: verás cuánto te queda y cuánto es por día. No bloquea nada ni te manda avisos.
• Resumen te muestra en qué se fue tu plata, con qué pagaste y cuánto gastaste en los últimos meses.
• Busca un movimiento por texto, por categoría o por monto.

Cuentas claras con tu gente
• Anota quién te debe y a quién le debes. Las deudas van aparte: no se suman a tus gastos.
• Anota los pagos, completos o por partes.
• ¿Pagaste por todos? Reparte ese gasto: queda tu parte y lo que te debe cada uno.
• Arma un mensaje para pedir tu plata. Nada sale hasta que tú lo envías.

Tus datos se quedan contigo
• No tienes que crear una cuenta y funciona sin internet.
• Lo que anotas se guarda en tu teléfono. No lo subimos a ningún servidor.
• Si tienes activada la copia de seguridad de Android y un bloqueo de pantalla, Android puede guardar lo que anotas, cifrado, en tu cuenta de Google.
• Guarda una copia en un archivo cuando quieras y tráela de vuelta, también en otro teléfono.
• Saca todos tus movimientos en una tabla CSV, para Excel.
• Antes de cambiar de teléfono o desinstalar la app, guarda ese archivo: la copia de Android puede estar atrasada o no existir, y nosotros no podemos recuperar lo que anotaste.
• Para encontrar y corregir fallas usamos Firebase Crashlytics, de Google. Recibe datos técnicos, como el error que ocurrió, el modelo de tu teléfono e identificadores al azar de la instalación y de la sesión de uso.

Lo que no hace
• No se conecta a tu banco ni ve tus saldos.
• No tiene anuncios ni versión de pago.
• No te manda notificaciones.
• No maneja otras monedas: solo soles.

La ves en oscuro, en claro o como esté tu teléfono.
```

## Counting the characters

Characters, not bytes. This prints the three counts, in the order above:

```bash
python3 -c 'import re; t = open("docs/play/listing.md", encoding="utf-8").read(); print([len(b) for b in re.findall(r"^```\n(.*?)\n```$", t, re.S | re.M)][:3])'
```

The limits are Play's: [Create and set up your app](https://support.google.com/googleplay/android-developer/answer/9859152).
Its [metadata policy](https://support.google.com/googleplay/android-developer/answer/9898842) also
keeps emojis, capitals for emphasis, prices and promotion out of the name, and lists of keywords out
of the descriptions.

## What's new

Written for each release, against what that release changed. It is never kept here: an old note in
this file ends up published as if it were the current one.

## Category and tags

- Category: **Finance**.
- Tags: personal finance and expense tracking. No budget tag: the app has one limit that informs,
  not budgets (`docs/PRODUCT_REQUIREMENTS.md`, W-05).

## Console settings

| Field | Value |
|---|---|
| Main language | `es-419` (Spanish, Latin America) |
| Contains ads | No |
| In-app purchases | No |
| Restricted access | No |
| Privacy policy URL | https://emm3000.github.io/Just-Chill/play/ (GitHub Pages, from `docs/play/privacy-policy.md`) |
| Account deletion URL | The same page, section "Cómo eliminar tu cuenta de JustChill", for accounts made with an old version |
| Contact email | edgardo.emm20@gmail.com |
| Target audience | 18+ |
| First countries | Peru; the rest of Latin America if people ask for it |

## Pictures

**Taken on 2026-12-29, not uploaded yet.** The owner holds the files, outside the repo. The next set is
shot in an emulator pass (`docs/agents/multi-session.md`).

### Sizes

From [Add preview assets](https://support.google.com/googleplay/android-developer/answer/9866151),
read on 2026-12-28:

| Asset | What Play asks for |
|---|---|
| Phone screenshots | 2 to 8. JPEG or 24-bit PNG with no alpha, up to 8 MB each, each side from 320 to 3,840 px, the long side at most 2.3 times the short one. To be eligible for recommendations: at least four, in portrait 9:16 and at least 1080×1920 |
| Feature graphic | Required. 1024×500, JPEG or 24-bit PNG with no alpha |
| Icon | 512×512, 32-bit PNG with alpha, up to 1,024 KB |

Ours are seven phone screenshots of **1080×1920**, exported as 24-bit PNG. The words go in a band at
the top of at most 384 px, because Play wants a tagline to take no more than 20 % of the picture.
Under it goes the whole screen, scaled and never cropped or redrawn.

### The list to shoot

In this order: the first ones are what people see before they open the listing.

| # | Screen | State | Theme | Words over it | Alt text (140 characters at most) |
|---|---|---|---|---|---|
| 1 | Inicio | The current month, past its middle, with a limit and money left; the line under the dotted limit and two days of movements | Oscuro | Mira cuánto te queda | Inicio de JustChill con lo que queda del límite del mes, la línea de gastos y los últimos movimientos. |
| 2 | Anotar | A spend with S/ 18.00 typed and the category chips on screen, nothing tapped yet | Oscuro | Escribe cuánto y toca en qué | Pantalla para anotar un gasto de 18 soles, con el teclado y las categorías para guardarlo. |
| 3 | Inicio | Just after that save, with the notice "Guardaste S/ 18.00 en Comida" and Deshacer | Oscuro | ¿Te equivocaste? Deshacer | Aviso de que se guardó un gasto de 18 soles en Comida, con el botón Deshacer. |
| 4 | Resumen | The current month, with income, five or more categories and earlier months to compare | Oscuro | Entiende en qué se va | Resumen del mes con lo gastado en cada categoría. |
| 5 | Deudas | Two people under "Te deben" and one under "Debes" | Oscuro | Quién te debe y a quién le debes | Lista de deudas con el total que te deben y lo que tú debes. |
| 6 | Repartir | A dinner of S/ 120.00 among the user and two people, in equal parts, before saving | Oscuro | ¿Pagaste por todos? Reparte | Un gasto de 120 soles repartido en partes iguales entre tres personas. |
| 7 | Inicio | The same month as in 1 | Claro | En oscuro o en claro | Inicio de JustChill en el tema claro, con lo que queda del mes. |

The feature graphic is the mark and "Anota lo que gastas y relájate" on `#0E0F12`, with no phone
drawn, and nothing important near the edges.

### Rules for every picture

- **Build:** `prodDebug` (`./gradlew :androidApp:installProdDebug`, scoped to the pool device). The
  `dev` flavor is named EMM-DEV.
- **Data:** all of it invented and typed in the app. The people are "Ana", "Luis" and "Rosa", with no
  surname. Never the owner's device, a copy of their data or anybody's real name, email or debt.
- **Brands:** what the user pays with is "Efectivo", "Billetera" and "Tarjeta". No bank or wallet of
  somebody else is named.
- **Screen:** Spanish, font scale 1, status bar with no notifications. No hand and no phone frame.
- **Words:** no price, no ranking, no "nuevo", and no call to install.
- The figures agree from one picture to the next: 1, 3, 4 and 7 show the same month.

## Icon

`androidApp/src/prod/ic_launcher-playstore.png` (512×512): Noche's mark, a j lying back, in lime
`#C9F24B` on `#0E0F12`. It is rendered from the middle 72dp of `ic_launcher_foreground.xml` over
`window_background`: when the mark or the ground changes, render it again. The file has no alpha
channel and Play asks for a 32-bit PNG with one, so export it with alpha, fully opaque, before
uploading it.
