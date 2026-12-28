# Play Store listing — JustChill

> Copy listo para pegar en Google Play Console (alpha cerrada).
> Normalizado a **tú** (peruano), coherente con el manifesto in-app
> y la política de privacidad.
>
> El copy de la ficha sigue vigente. El `versionName` sale del último tag de
> git, no de este archivo.

---

## Título de la app (límite 30 caracteres)

```
JustChill — plata clara
```

(24 chars. Si prefieres más punchy y direccional: `"JustChill: cuánto entra y sale"` — exactamente 30, cero margen.)

## Descripción corta (límite 80 caracteres)

```
Tu plata vive en tu celular. Sabe cuánto entra y sale, en 30 segundos al día.
```

(77 chars.)

## Descripción larga (límite 4000 caracteres)

```
Tu plata vive en tu celular. La app completa funciona sin cuenta y sin internet.

JustChill es una app para anotar cuánto entra y cuánto sale, sin hacerse la complicada.

QUÉ HACE:
• Anotas tus ingresos y gastos en pocos taps.
• Ves un reporte de qué ingresos te entran este mes — el sueldo, lo del freelance, las propinas, las ventas. Cada fuente clara.
• Comparas con el mes pasado. Sin dashboards, sin gráficos raros.
• Mensual, en soles, listo.

QUÉ NO HACE (y no lo va a hacer):
• No te obliga a crear cuenta.
• No se conecta a tu banco.
• No te manda notificaciones diarias.
• No te vende premium ni te muestra anuncios.
• No sincroniza tu data entre celulares.
• No tiene "presupuestos" que te policíen.
• No te enseña educación financiera porque no la necesitas — ya eres adulto.

PARA QUIÉN:
Para el que tiene un sueldo pero también vende cosas por Instagram, hace consultoría freelance, recibe propinas o tiene ingresos que cambian mes a mes. Para el que quiere SABER cuánto realmente entra, no que le pidan ser "más disciplinado".

TU PRIVACIDAD:
Tus movimientos viven en tu celular y no se suben a ningún servidor. Sin cookies. Sin analytics de tu uso. Puedes crear una cuenta si quieres, pero lo único que guardamos de ella es tu correo. Si quieres respaldar tu data, exportas un JSON y lo guardas tú donde quieras.

Si reinstalas la app sin exportar primero, la data se pierde. Es el precio de que tu plata no esté en un servidor — y nos parece justo.

JustChill es para gente que ya está cansada de las apps que tratan a su billetera como un proyecto de productividad. Solo tú, tu plata, y la verdad.
```

(~1615 caracteres.)

## What's new

Se escribe en cada release, contra lo que esa release realmente cambió. No se
archiva aquí: una nota vieja en este archivo termina publicada como si fuera la
actual.

## Categoría sugerida

- Categoría principal: **Finanzas**
- Categoría secundaria: ninguna

## Etiquetas / tags

`finanzas personales`, `presupuesto`, `Perú`, `soles`, `ingresos`,
`gastos`, `sin internet`, `local`, `privado`

## Configuración del listing en Console

| Campo | Valor |
|---|---|
| Idioma principal | `es-419` (Español Latinoamérica) |
| Contiene anuncios | No |
| Compras dentro de la app | No |
| Acceso restringido | No |
| URL política de privacidad | https://emm3000.github.io/Just-Chill/play/ (GitHub Pages, fuente: `docs/play/privacy-policy.md`) |
| Email de contacto | edgardo.emm20@gmail.com |
| Audiencia objetivo | 18+ |
| Distribución geográfica inicial | Perú (expandir Latam si pedidos lo justifican) |

## Screenshots requeridos

Play Store alpha mínimo: **2 capturas por dispositivo**.
- 4 pantallas a fotografiar: Ver, Reporte, AddTransaction, Perfil.
- Formato recomendado: 1080×1920 (FHD vertical).
- Formato alternativo aceptado: 1080×2400 (algunos celulares modernos).

Puedes generarlas con:

```bash
# 1. abrir cada pantalla en el emulador / device
adb shell screencap -p /sdcard/sc.png && adb pull /sdcard/sc.png home1.png
```

## Ícono de Play Store

`androidApp/src/prod/ic_launcher-playstore.png` (512×512): la marca de Noche, una j
recostada, en lima `#C9F24B` sobre `#0E0F12`. Se renderiza a partir de los 72dp centrales de
`ic_launcher_foreground.xml` sobre `window_background`: si la marca o el fondo cambian, hay que
volver a renderizarlo.
