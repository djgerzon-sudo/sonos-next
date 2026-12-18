# Sonos Next

Evolución independiente de [App Sonos](https://github.com/djgerzon-sudo/Sonos-app), para Android y bocinas Sonos clásicas.

## Vista previa
Abre [docs/preview.html](docs/preview.html) para revisar la propuesta visual de la pantalla principal.

## Reglas funcionales
Las reglas permanentes están documentadas en [docs/REGLAS_FUNCIONALES.md](docs/REGLAS_FUNCIONALES.md). Se conservan entre versiones.

## Objetivos técnicos
- Mantener el control de Sonos clásico mediante SSDP y UPnP/SOAP.
- Mejorar el ciclo de vida del servidor HTTP local y la continuidad del streaming.
- Añadir servicio multimedia persistente y controles de pantalla bloqueada (MediaSession).
- Gestionar el volumen de forma contextual: Sonos mientras reproduce; Android cuando se pausa o pierde conexión.
- Reducir latencia sin sacrificar estabilidad.

## Estado de desarrollo
- [x] Repositorio independiente.
- [x] Base Android importada.
- [x] Propuesta visual inicial.
- [ ] Revisar y aprobar diseño.
- [x] Cola visible con lista ordenada y restauración tras escanear.
- [x] Playlists persistentes y carga de playlist completa a la cola.
- [x] Menú de pulsación prolongada en pistas de biblioteca, carpetas, playlists y cola.
- [x] Ocultar pista sin borrar el archivo.
- [x] Exclusión de medios de WhatsApp y formatos no admitidos.
- [x] Retirar EQ y efectos que no procesaban el audio enviado a Sonos.
- [ ] Validar compilación y pruebas de dispositivo.
