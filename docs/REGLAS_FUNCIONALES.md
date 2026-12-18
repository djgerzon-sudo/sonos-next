# Reglas funcionales permanentes de Sonos Next

Estas reglas se conservan entre versiones. Ninguna mejora visual puede reemplazarlas.

## Reproducción y calidad
- Preservar la calidad de audio y el flujo de reproducción que el usuario validó en Sonos Next 1.1.0.
- No modificar códecs, búfer, servidor HTTP, streaming por rangos ni ruta de audio salvo que una prueba demuestre una mejora sin degradar la calidad.
- El servidor de streaming debe sobrevivir al cambio de pantalla y continuar disponible mientras Sonos reproduce.
- Conservar controles de pantalla bloqueada: reproducir/pausar, anterior y siguiente.
- Mientras Sonos reproduce, las teclas laterales controlan el volumen Sonos. Al pausar, detener o desconectar Sonos, Android recupera el control del volumen multimedia.
- No reproducir simultáneamente en teléfono y Sonos salvo que el usuario active expresamente el sonido del teléfono.

## Efectos que sí deben modificar el audio
- El balance estéreo modifica las muestras PCM del reproductor local mediante un AudioProcessor de Media3.
- Cuando la salida es Sonos, el balance se aplica mediante RenderingControl SetVolume por canales LF/RF; si el dispositivo rechaza esos canales, la app debe informar que no se aplicó y no fingir éxito.
- El volumen maestro debe aplicarse a la salida activa; no mostrar porcentajes superiores al máximo real del destino.
- EQ, compresor y reverberación no se mostrarán mientras el audio enviado directamente a Sonos no tenga una ruta DSP real.

## Cola y listas de reproducción
- La cola debe mostrar las canciones reales, en orden, no solamente un contador.
- Mostrar claramente la canción actual, la siguiente y las posteriores.
- La cola cargada debe mantenerse al navegar entre pantallas y al cerrar/reabrir la app; restaurar sus elementos cuando la biblioteca termine de escanear.
- Al reproducir desde una playlist, cargar esa playlist completa en la cola y respetar su orden.
- Anterior/siguiente recorren la cola cargada; no deben sustituirla por la biblioteca de forma accidental.
- Las playlists creadas por el usuario y su orden deben persistir entre sesiones.
- Se permite renombrar una playlist; los nombres deben ser únicos y no vacíos.
- Eliminar una playlist nunca elimina los archivos de audio.
- Las flechas de reordenamiento deben deshabilitarse cuando no existe movimiento posible.
- Se permite crear una playlist desde el menú contextual de cualquier pista.

## Menú contextual de archivos
- Mantener pulsación prolongada sobre cada archivo reproducible en cualquier lista de la app.
- El menú debe permitir: agregar a playlist existente, crear playlist y agregar, ocultar de la biblioteca y eliminar el archivo del dispositivo.
- Ocultar solo lo excluye de Sonos Next; no borra el archivo.
- Eliminar debe pedir confirmación y utilizar el permiso del sistema Android cuando el archivo esté protegido por almacenamiento compartido. Nunca simular una eliminación exitosa.
- Aplicar el mismo menú a las pistas en Biblioteca, Carpetas, playlists y cola.

## Biblioteca y formatos
- Mostrar solo archivos de audio reproducibles y compatibles con el servidor Sonos.
- Formatos admitidos por esta versión: MP3, FLAC, WAV y M4A.
- Excluir audios de WhatsApp y sus carpetas de medios/voice notes; no mostrar notas de voz ni formatos de mensajería no admitidos (incluidos OPUS, OGG, AMR y 3GP).
- Mantener la exclusión de carpetas configurada por el usuario.
- La búsqueda, orden y sección de recién agregados deben operar sobre archivos reales del almacenamiento.
- No reducir ni alterar la lista de formatos establecida sin autorización expresa.

## Interfaz sin controles decorativos
- Todo botón, tarjeta de acción, pestaña, interruptor o deslizador visible debe ejecutar una acción real y verificable.
- Si una función no puede operar sobre la salida seleccionada (por ejemplo, ecualización del audio enviado directamente a Sonos), retirar su control de la interfaz en lugar de mostrar un control falso.
- No mostrar indicadores de cola, EQ ni acciones que no abran o ejecuten su función.
- No compilar una versión de prueba hasta que las funciones declaradas estén conectadas y se hayan ejecutado las pruebas disponibles.

## Regla de compatibilidad
- Sonos Next es un repositorio independiente; no modificar el repositorio original App Sonos.
- Cualquier cambio futuro debe conservar estas reglas y las mejoras de estabilidad de la versión validada.
