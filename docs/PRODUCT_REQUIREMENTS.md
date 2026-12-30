# PRODUCT REQUIREMENTS — límites de alcance y criterios no funcionales

Este doc no describe lo construido: eso lo describe el código. Quedan las dos cosas que el
código no puede mostrar — **qué está fuera de alcance** y **contra qué criterios se juzga lo
que entra**.

**Los ids de fila de §1 son inmutables**: los ADRs enmiendan este doc citándolos (ADR 001 →
W-02 / W-03 / W-11; ADR 009 → W-04, W-08; ADR 029 → W-05). Renumerar rompe esas referencias.

---

## 1. Won't have — explícitamente fuera de alcance

Estas no se construyen. Si una se mueve a alcance, se renegocia el positioning primero y la
decisión se firma en un ADR.

| ID | No se hace | Razón |
|---|---|---|
| W-01 | **Conexión al banco / bank-sync** | La app es de captura manual; el bank-sync arrastra permisos, credenciales y soporte que un side project unipersonal no sostiene. |
| W-04 | **Multi-cuenta compartida (parejas, equipos)** | El producto es individual. ADR 009 se apoya en esta fila: sin dos escritores concurrentes, la replicación fila a fila no se paga. |
| W-05 | **Presupuestos que bloquean, avisan o se reparten por categoría** | La app observa, no vigila. ADR 029 admite un solo límite para todo el mes, opcional: dice cuánto queda, y no bloquea, no avisa ni regaña. |
| W-06 | **Multi-moneda** | Solo soles. |
| W-07 | **Cursos / lecciones de educación financiera** | No es una app de contenido. |
| W-08 | **Notificaciones push diarias / gamificación / badges** | Anti-complejidad. ADR 009 se apoya en esta fila: no hay feature que exija un servidor que lea las filas. |
| W-09 | **Suscripción premium / paywall** | Gratis, sin paywall. Un muro sobre features básicas es traición al posicionamiento. |
| W-10 | **Anuncios** | Sin ads. La declaración de advertising ID en Play Console tiene que decir "No" (`docs/play/advertising-id.md`). |
| W-12 | **OCR / lectura automática de notificaciones Yape** | Se eligió el mensaje radical (manual, 30 segundos) por sobre la integración audaz. |
| W-13 | **Movimientos recurrentes / autocobros programados** | Retirados por ADR 023: una plantilla mensual que igual había que confirmar a mano no ahorraba tiempo. La tabla y la sección del snapshot se conservan. |

### Revisados como opcionales opt-in (ADR 001)

Estos tres eran Won't. Siguen siendo **opt-in**: la app funciona 100% sin ellos, sin cuenta y
sin red, y el estado "sin cuenta" es permanente y soportado.

| ID | Decisión original | Estado |
|---|---|---|
| W-02 | **Cloud backend propio** | **Opt-in.** Supabase solo se usa si el usuario activa el respaldo desde Perfil (ADR 009 reemplaza "sync" por "respaldo" sin tocar la fila). |
| W-03 | **Google Sign-In / cuenta** | **Opcional.** Cuenta email/password o Google Sign-In, únicamente si el usuario quiere respaldo. |
| W-11 | **Sync entre dispositivos** | **Opt-in**, y ADR 009 lo redujo a snapshot backup: no hay replicación fila a fila ni convergencia multi-device. |

---

## 2. Criterios no funcionales

| Área | Requisito |
|---|---|
| **Arranque** | <3s primer launch (cold), <1s warm, en gama media. |
| **Registro de un movimiento** | <15s extremo a extremo para el usuario habitual: Anotar, el monto y la categoría, que son dos taps más las teclas del monto (ADR 028). Cualquier cambio que sume un tap al flujo principal se rechaza. |
| **Primer uso** | El primer movimiento se guarda sin crear nada antes: ni cuenta, ni categoría, ni límite, ni sesión. |
| **Tamaño del APK** | Objetivo <15MB, hard limit 25MB. |
| **Mínimo Android** | `minSdk` no es uniforme entre módulos, y eso es deliberado: la fuente es `build-logic/.../BuildConventions.kt`. |
| **Idioma** | Solo español. Sin fallback a inglés, sin selector. |
| **Accesibilidad** | Texto escalable sin breakage, contraste WCAG AA en los dos temas, content descriptions en elementos interactivos. TalkBack está comprometido en anotar, en Deshacer y en el resumen del mes; en el resto de la app, no. |
| **Offline** | 100% funcional sin red para lectura y escritura. **Lo anotado no sale a ningún servidor nuestro sin consentimiento explícito**: sin cuenta, la app no lo envía. La única red sin cuenta es Crashlytics, solo en `prod`. |
| **Persistencia** | SQLDelight local es la única fuente de verdad. Un crash o force-close no pierde data. Toda migración preserva la data del usuario. |
| **Batería** | Sin WorkManager periódico ni servicios en segundo plano. Con sesión activa, el respaldo corre en background/resume; sin sesión, la única red es la de Crashlytics en `prod`. |
| **Crashes** | Telemetría solo en el flavor `prod`. El flavor `dev` no reporta (`androidApp/CLAUDE.md`). |

---

## 3. Criterio de aceptación

Una feature entra solo si cumple **todo** esto:

- No está en §1.
- Le ahorra tiempo al usuario o le aporta claridad. "Queda bonito" y "todas las apps lo tienen"
  no son razones.
- No reduce la velocidad de registro de un movimiento.
- Es descubrible: no requiere onboarding ni tutorial para encontrarse.
- No pide data del usuario que la app no necesita para funcionar.
