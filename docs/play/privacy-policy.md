---
title: Política de privacidad — JustChill
permalink: /play/
---

# Política de privacidad — JustChill

**Última actualización**: 2026-12-30

JustChill es una app para anotar tus gastos e ingresos. Esta política
explica qué guarda, qué sale de tu teléfono y cómo lo borras. Donde una
versión de la app se comporta distinto a otra, lo decimos. Tu versión
aparece dentro de la app: en Ajustes en las versiones nuevas, y en Más o
en Perfil en las anteriores.

## Lo que anotas se queda en tu teléfono

La app funciona sin cuenta y sin internet. Guarda en tu teléfono:

- tus movimientos: monto, fecha, categoría, con qué pagaste y la nota
  que escribas;
- tus categorías y la lista de con qué pagas;
- tus deudas y sus pagos: el nombre que escribiste de cada persona, los
  montos, las fechas, el interés si lo pusiste, si el pago fue en
  efectivo o por transferencia, y tus notas;
- el límite del mes, si pones uno (en las versiones posteriores a la
  2.7.0);
- los movimientos recurrentes que hayas creado en versiones antiguas;
- tus ajustes de la app y la fecha de la última vez que guardaste tus
  datos en un archivo.

Nada de esto se sube a nuestros servidores. La única excepción es una
sincronización que tuvieron algunas versiones antiguas y que ya no
existe: la explicamos más abajo.

## Lo que sale de tu teléfono porque tú lo envías

Puedes guardar tus datos en un archivo, sacar tus movimientos en una
tabla o compartir un texto desde la app. Tú eliges a dónde va, y desde
ahí se aplican las reglas de la app o del servicio que elegiste.
Nosotros no recibimos copia.

Si anotas los nombres de otras personas, piensa también en ellas antes
de compartir ese archivo.

## La copia que puede hacer Android

Android tiene su propia copia de seguridad, que se activa en los ajustes
del teléfono y va a tu cuenta de Google. Esa copia es tuya: nosotros no la
vemos ni la recibimos. Lo que pasa con JustChill depende de tu versión.

**Versiones posteriores a la 2.7.0**: si tienes esa copia activada, Android
puede incluir lo que anotaste en JustChill, también lo que borraste y sigue
marcado como borrado, y tus ajustes de la app. Nunca incluye la sesión que
haya dejado una versión anterior.

- **En tu cuenta de Google solo se guarda cifrada.** Para eso tu teléfono
  necesita un bloqueo de pantalla, como un PIN o un patrón. Sin él, Android
  no guarda ahí lo que anotaste.
- **Puede estar atrasada.** Android decide cuándo la hace, no más de una vez
  al día, y guarda solo la última. Le puede faltar lo que anotaste al final,
  y puede que no haya ninguna.
- **Cómo vuelve.** Android la ofrece cuando configuras un teléfono, y puede
  traerla también cuando vuelves a instalar la app.
- **Si no la quieres**, desactiva la copia de seguridad en los ajustes de tu
  teléfono. Ese ajuste es de todo el teléfono, no solo de JustChill: lee lo que
  dice Android antes de confirmar.

**Versiones 2.5.0 a 2.7.0**: la app no permite esa copia.

**Versiones 2.4.0 y anteriores**: si tenías activada la copia de
seguridad de Android, tu teléfono podía guardar los datos de la app, con
todo lo que habías anotado, en tu cuenta de Google. Si habías entrado con tu
cuenta de JustChill, esa copia también podía guardar tu sesión.

**Para borrarla**: una copia que ya se hizo puede seguir en tu cuenta de
Google aunque cambies de versión o borres la app. Desde ahí se borra: Google
explica cómo en
[su página de ayuda](https://support.google.com/android/answer/2819582).
Lee antes su aviso, porque borrar todo elimina también las copias de tus
teléfonos y de WhatsApp.

**De un teléfono a otro**: cuando pasas tus cosas directamente a un teléfono
nuevo, Android puede copiar también lo que anotaste en JustChill. Con las
versiones posteriores a la 2.7.0 van solo lo que anotaste y tus ajustes de la
app, nunca una sesión. Con la 2.4.0 o una anterior puede pasar en cualquier
teléfono que permita ese traspaso; de la 2.5.0 a la 2.7.0, solo en los de
algunas marcas.

## Lo que recibe Google

La versión publicada en Google Play usa Firebase Crashlytics, de Google,
para que podamos encontrar y corregir fallas. Google recibe:

- los errores que cierran la app y algunos de los que la app logra
  manejar: el tipo de error, en qué parte del código ocurrieron y
  cuándo, y en algunos casos su mensaje, como explicamos más abajo;
- el modelo de tu teléfono, la versión de Android y la de la app, la
  memoria y el espacio de almacenamiento, y si el teléfono está rooteado;
- identificadores al azar de la instalación y de la sesión de uso, que
  sirven para contar a cuántas instalaciones les pasó un error;
- datos básicos de cada vez que abres la app, como el momento, el modelo
  del teléfono y el tipo de conexión, aunque no haya ningún error;
- mensajes de diagnóstico que escribe la app. Hasta la versión 2.7.0 podían
  decir, por ejemplo, que no se pudo leer la sesión guardada o en qué paso
  falló un borrado de cuenta.

En los mensajes de diagnóstico, que escribimos nosotros, no ponemos tus
montos, tus notas ni los nombres que anotaste.

El mensaje de un error, en cambio, lo escribe a veces Android u otro
componente, y puede citar un dato que la app estaba usando en ese momento:

- **Versiones posteriores a la 2.7.0**: la app quita ese mensaje antes de
  entregar el error. Solo puede quedar si la app falla apenas empieza a
  abrirse, cuando todavía no ha leído nada de lo que anotaste. Así, Google
  recibe el tipo de error y en qué parte del código ocurrió, nunca lo que
  anotaste.
- **Versiones 2.7.0 y anteriores**: el error se envía con su mensaje, y no
  podemos asegurar que nunca cite uno de tus datos.

Los datos viajan cifrados. Google conserva los reportes y sus
identificadores 90 días y después empieza a borrarlos, según
[su documentación](https://firebase.google.com/support/privacy).

No usamos esos datos para publicidad. La app no tiene anuncios. Desde la
versión 2.2.0 tampoco usa el identificador de publicidad ni registra qué
pantallas abres o cuántos movimientos anotas.

**Versiones 2.1.0 y anteriores**: incluían además Google Analytics para
Firebase con su configuración de fábrica. Según
[Google](https://support.google.com/analytics/answer/11582702), así
recoge un identificador de la instalación, el identificador de publicidad
del teléfono y una ubicación aproximada a partir de la dirección IP, junto
con [eventos automáticos](https://support.google.com/analytics/answer/9234069)
como la primera apertura, el inicio de cada sesión y la pantalla abierta.
La app no agregaba eventos propios. Lo quitamos en la versión 2.2.0: si
tienes una anterior, actualízala.

Si quieres una versión que no envíe nada a Crashlytics, puedes compilar
la app desde el código fuente con el flavor `dev`.

## Si creaste una cuenta con una versión anterior

JustChill ya no tiene cuentas. Algunas versiones anteriores a la 2.7.0
permitían crear una, con tu correo y una contraseña o con tu cuenta de
Google. La 2.7.0 ya no lo permite, pero mantiene la sesión que estuviera
abierta. Las versiones posteriores a la 2.7.0 no usan ninguna cuenta. Esta
sección es para quien creó una: esa cuenta sigue existiendo hasta que se
elimine.

Tu cuenta está en Supabase, el servicio que usamos para manejarlas. Ahí
queda guardado:

- tu correo;
- si usaste una contraseña, su hash, que no permite leerla;
- si entraste con Google, los datos básicos de perfil que Google envía
  con tu correo: tu nombre, el enlace a tu foto y el identificador de tu
  cuenta. Nunca recibimos tu contraseña de Google ni tenemos acceso a tu
  Gmail o a tus contactos;
- datos técnicos de tus sesiones, como las fechas, la dirección IP y el
  programa desde el que te conectaste.

**Si tienes la 2.7.0 o una anterior y tu sesión sigue abierta**, la app puede
conectarse con Supabase para mantenerla. Desde la 2.5.0, en esa conexión no
va nada de lo que anotas. Las versiones posteriores a la 2.7.0 no se conectan:
los datos de esa sesión pueden quedar en tu teléfono, sin uso, hasta que
borres los datos de la app o la desinstales.

**Si usaste una versión que sincronizaba**, puede quedar en Supabase una
copia de los movimientos, las categorías, la lista de con qué pagas y los
movimientos recurrentes de esa época. Desde la 2.5.0 la app ya no sube nada
nuevo. Las deudas nunca se subieron.

No vendemos estos datos ni los usamos para nada más que tu cuenta.

## Cómo eliminar tu cuenta de JustChill

- **Escríbenos** a edgardo.emm20@gmail.com desde el correo de tu cuenta y
  pide que la eliminemos. Sirve con cualquier versión, aunque ya no
  tengas la app. Lo hacemos en un máximo de 30 días.
- **Desde la app, si tienes la 2.7.0 o una anterior y tu sesión sigue
  abierta**: entra a Más (o Perfil, en las más antiguas) y toca "Eliminar
  cuenta". Ahí mismo está "Cerrar sesión".
- **En las versiones posteriores a la 2.7.0**, la app ya no tiene cuentas y
  no puede eliminarla. Escríbenos.
- **Si tu sesión ya no está abierta**, la app no muestra tu cuenta, y en la
  versión 2.7.0 tampoco puedes volver a entrar. Escríbenos.

Al eliminarla se borran tu cuenta, con tu correo y tus datos de perfil, y
todo lo que quede de la sincronización antigua. Lo que está en tu
teléfono no cambia.

## Cómo borrar lo que está en tu teléfono

- **Un movimiento, una deuda o un pago**: bórralo en la app. Deja de
  aparecer, y en la base de datos de tu teléfono queda marcado como
  borrado.
- **Todo lo que hay en el teléfono**: desinstala la app, o borra sus
  datos desde los ajustes de Android. Sin una copia no se puede
  recuperar. Eso no borra los archivos que guardaste ni la copia que Android
  pudo dejar en tu cuenta de Google, y si vuelves a instalar la app, Android
  puede traer esa copia. Cómo borrarla está en "La copia que puede hacer
  Android".

## Si cambias de teléfono

Guarda antes tus datos en un archivo desde la app y tráelos en el
teléfono nuevo. Es la forma segura, con cualquier versión.

Con las versiones posteriores a la 2.7.0, Android también puede ofrecerte su
copia cuando configuras el teléfono nuevo. No cuentes solo con ella: puede no
existir o estar atrasada. Nosotros no podemos recuperar lo que anotaste, y
tener una cuenta no cambia eso.

## Cambios a esta política

Si cambia lo que la app guarda o envía, actualizamos esta página antes de
publicar esa versión, con la fecha de arriba.

## Contacto

Edgardo Muñoz — edgardo.emm20@gmail.com
