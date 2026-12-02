# ajuste-service — Servicio de ajuste temporal (S3 / S7 / S10)

Microservicio de ComparaPrecios Perú. Recibe un monto histórico y un periodo de origen, consulta al BCRP el IPC de Lima
Metropolitana (PN38705PM) y el tipo de cambio promedio (PN01207PM) y devuelve el monto expresado en moneda de otro
periodo con **dos criterios**: IPC y tipo de cambio.

- Aplicación Spring Boot 4.1.3 / Java 25 **independiente** (su propio `pom.xml`, `mvnw`, proceso y puerto **8081**).
- Única dependencia externa: BCRPData. No usa base de datos ni conoce a la OECE.
- La aplicación principal (puerto 8080) lo invoca por HTTP desde `AjusteRemoto`.

## Contrato

| Método y ruta | Uso | Respuestas |
|---|---|---|
| `GET /api/v1/ajustes?monto=551.89&origen=2024-07&destino=2026-06` | Ajusta un monto. `destino` es opcional (último mes con ambas series). Mismo contrato que tenía la API única. | 200 `AjusteTemporal` · 400 dato inválido · 503 BCRP caído |
| `POST /api/v1/ajustes/lote` | Ajusta varios montos con **una sola** consulta al BCRP. | 200 `RespuestaLote` · 400 · 503 |
| `GET /api/v1/estado` | Comprueba que el servicio está levantado. | 200 |

Cuerpo del lote:

```json
{ "destino": "2026-06",
  "items": [ { "id": "ate", "monto": 551.89, "origen": "2024-07" } ] }
```

Un item que no se puede ajustar (por ejemplo, un mes sin dato) no tumba el lote: vuelve con `ajuste: null` y el motivo en `error`.

Error (igual que la API principal): `{"fecha":"...","estado":503,"fuente":"BCRP","mensaje":"..."}`

## Ejecutar

```bash
cd ajuste-service
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
curl http://localhost:8081/api/v1/estado
curl "http://localhost:8081/api/v1/ajustes?monto=551.89&origen=2024-07&destino=2026-06"
```

Resultado esperado del caso Ate: `montoSegunIpc` 582.36 y `montoSegunTipoCambio` 499.38.

## Pruebas

```bash
./mvnw clean verify
```

Reúne las pruebas de cálculo, del adaptador BCRP y del cliente HTTP (copiadas de la aplicación principal) más
`AjusteApiTest`, que prueba el contrato HTTP con el BCRP simulado.

## Configuración (`application.properties`)

`server.port=8081`, `bcrp.base-url`, `bcrp.serie-ipc`, `bcrp.serie-tc`, `http.connect-timeout=5000`,
`http.read-timeout=15000`, `http.reintentos=2`.
