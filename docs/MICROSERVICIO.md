# Microservicio de ajuste temporal

El ajuste temporal (S3 con S7 y S10) se ejecuta como una aplicación Spring Boot independiente: `ajuste-service/`, puerto 8081.
La aplicación principal (puerto 8080) lo llama por HTTP.

## Qué cambió respecto de la aplicación única

| Antes | Ahora |
|---|---|
| `OrquestadorConsulta` llamaba directamente a `BcrpAdapter` y `CalculadoraAjuste`. | `OrquestadorConsulta` usa el puerto `ServicioAjusteTemporal`. |
| El BCRP se consultaba desde el proceso de la API. | Solo `ajuste-service` consulta al BCRP. |
| — | Implementación por defecto `AjusteRemoto` (HTTP al puerto 8081). |
| — | `AjusteLocal` conserva la lógica dentro del proceso (`ajuste.modo=local`): las pruebas de integración y la contingencia. |

El modo se elige con `ajuste.modo` (`remoto` por defecto). `ajuste.url=http://localhost:8081`.

## Ejecución conjunta

Terminal 1: `cd ajuste-service && ./mvnw spring-boot:run`
Terminal 2 (raíz del repositorio): `./mvnw spring-boot:run`

Comprobación: `curl "http://localhost:8080/api/v1/antecedentes?termino=TONER&desde=2024&hasta=2026"` → `estadoBcrp: "OK"`.

## Falla controlada (para la demostración)

Detener la terminal 1 y repetir la consulta: la API principal responde 200 con los precios originales,
`estadoBcrp: "NO DISPONIBLE"` y la advertencia «No se pudo consultar el servicio de ajuste (...)».
Si el servicio está arriba pero el BCRP falla, el servicio responde 503 con `fuente: "BCRP"` y la API principal
muestra «No se pudo consultar el BCRP (...)».

## Por qué un endpoint de lote

La búsqueda ajusta hasta decenas de antecedentes. `POST /api/v1/ajustes/lote` mantiene la regla de una sola consulta
al BCRP por búsqueda; con un `GET` por antecedente serían decenas de consultas.
