# Gobernanza de servicios
responsable: Denny Alexander Fernández Montalvo
## Versionamiento
Todas las rutas empiezan con /api/v1, tanto en la app principal `AntecedenteController` como en ajuste-service `AjusteController`.
Si la API cambia, se puede crear /api/v2 sin romper a quien usa la v1.

## Validación
- Término: obligatorio, de 3 a 60 caracteres. Modelo: máximo 30.
- Años: de 2010 a 2100, y "desde" no puede ser mayor que "hasta".
- Monto: mínimo 0,01. El mes de destino no puede ser anterior al de origen (OrquestadorConsulta).
- Si algo está mal, se responde HTTP 400 con fuente "API".

## Tiempos de espera
OECE y BCRP: 5 s para conectar y 15 s para leer.
Hacia ajuste-service: 3 s para conectar y 60 s para leer. Es más tiempo porque ese servicio a su vez reintenta al BCRP.

## Reintentos (ClienteHttp)
http.reintentos=2, o sea 3 intentos en total.
Entre intentos espera cada vez un poco más -> 0,5 s, luego 1 s.
Un error 4xx no se reintenta: la petición está mal hecha y repetirla daría el mismo error.

## Carga sobre la OECE
Se leen 6 detalles en paralelo (oece.hilos-detalle=6).
Espera máximo 30 segundos por cada detalle.

## Degradación
Si falla el BCRP o ajuste-service: la búsqueda responde igual (HTTP 200), con los precios sin ajustar y estadoBcrp como "NO DISPONIBLE" y una advertencia de que no se pudo hacer el ajuste.
Si falla la OECE: responde HTTP 503, porque no hay datos disponibles.

## Errores
Todos los errores vienen en JSON con estos datos: fecha, estado, fuente y mensaje.

## Trazabilidad
Cada búsqueda se guarda en la base de datos.
GET /api/v1/consultas muestra las últimas 20.
Se usa H2 en memoria, así que el historial se borra al cerrar la aplicación.

## Propiedad
- OECE (E1, E2) y BCRP (E3) pertenecen a las entidades que los publican; el proyecto solo los consulta.
- Se consumen únicamente mediante adaptadores (`OeceAdapter`, `BcrpAdapter`), nunca desde el navegador.
- Los servicios S1 a S10 pertenecen al grupo y pasan por inventario -> implementación -> pruebas -> integración en `main`.

## Aislamiento
- Solo `OeceAdapter` conoce el formato OCDS de la OECE.
- Solo `BcrpAdapter` conoce el formato del BCRP.
- Si una fuente cambia su formato, solo se modifica su adaptador.

## Control de cambios
- Ramas por integrante, pull request a main y pruebas en GitHub Actions en `.github/workflows/pruebas.yml`

## Pendiente
- Caché: cada búsqueda vuelve a consultar a la OECE y al BCRP.
- Autenticación: la API no pide usuario ni contraseña.
- Historial permanente: el perfil PostgreSQL existe, pero no se comprobó que el historial se conserve al reiniciar.
