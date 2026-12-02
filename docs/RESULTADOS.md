# Resultado de las pruebas

## Ejecución local comprobada

- Fecha de finalización: **2026-11-16T16:36:31-05:00** (hora de Lima).
- JDK: **Zulu OpenJDK 17.0.13**; Maven **3.9.9**; Spring Boot **3.3.5**.
- Sistema: Linux x86_64. El script Windows se entrega, pero no se ejecutó en Windows.
- Operación: **Maven `clean verify`**. Se usó configuración de proxy propia del entorno
  para descargar dependencias; esa configuración no se incluye en el proyecto.
- Resultado: **BUILD SUCCESS**. **57 casos, 0 fallos, 0 errores y 0 omitidos**.
- Los 10 casos originales se ejecutaron primero y pasaron; se añadieron 47 ejecuciones.
- Las pruebas incluyen 17 casos de integración de API con componentes reales y HTTP externo simulado.

| Clase | Casos | Fallos | Errores |
|---|---:|---:|---:|
| IntegracionApiTest | 17 | 0 | 0 |
| ClienteHttpTest | 5 | 0 | 0 |
| BcrpAdapterResilienciaTest | 3 | 0 | 0 |
| OeceAdapterHttpTest | 3 | 0 | 0 |
| CalculadoraAjusteLimitesTest | 6 | 0 | 0 |
| CalculadoraAjusteTest | 2 | 0 | 0 |
| ClasificadorComparabilidadTest | 7 | 0 | 0 |
| ClasificadorLimitesTest | 7 | 0 | 0 |
| ExtractorModeloTest | 6 | 0 | 0 |
| OeceAdapterMapeoTest | 1 | 0 | 0 |
| **Total** | **57** | **0** | **0** |

## Cobertura de código

- Líneas: **510 de 544 (93.75 %)**.
- Ramas de decisión: **142 de 170 (83.53 %)**.
- Medición: JaCoCo 0.8.12 sobre las clases Java de producción, sin exclusiones añadidas.
- Reporte navegable: `evidencias/cobertura/index.html`.



## Comprobaciones HTTP con la aplicación encendida

Después de empaquetar el JAR se ejecutó la aplicación en el puerto 18080 con H2.
Se hicieron solicitudes HTTP reales, sin MockMvc ni respuestas externas simuladas.
Las fuentes se alcanzaron mediante el proxy de red del entorno de ejecución.

| Solicitud | HTTP observado | Resultado observado |
|---|---:|---|
| Historial `/api/v1/consultas` | 200 | Lista vacía en la instancia recién iniciada |
| Búsqueda con `termino=ab` | 400 | Validación de longitud del término |
| Ajuste BCRP, 551.89, 2024-07 → 2026-06 | 200 | IPC: 582.36; TC: 499.38 |
| Detalle OECE `ocds-dgv273-seacev3-1034013` | 200 | Ate; 136 unidades; monto 75056.50; precio unitario 551.89 |

El detalle de Ate recibió ajuste con referencia 2026-10: IPC 588.44 y TC 504.67.
Son resultados observados en esta ejecución; no están fijados en las pruebas
para consultas futuras. Solicitudes, fecha y respuestas están en
`evidencias/http-aplicacion-real.json`. No se ejecutó una búsqueda exhaustiva
en línea ni se comprobó PostgreSQL.

## Relación con la versión probada

El manifiesto `evidencias/codigo-sha256.txt` identifica los archivos de código,
pruebas y configuración utilizados. SHA-256 del manifiesto:

`306601c60b64baa6808d8033597dd5c18ddcee9b3e18682af0b8c3e4a754668e`

Los reportes JUnit conservan resultados y salidas; se retiró únicamente el
bloque de propiedades del entorno. El registro completo de Maven está incluido.
Si se modifica el código, ejecutar nuevamente las pruebas y usar la nueva evidencia.

## GitHub y la entrega

Repositorio de destino: https://github.com/CrLs19/comparaprecios.
El workflow ejecuta las pruebas al publicar cambios. La evidencia de esta sección
es local; el estado y los reportes de cada ejecución remota se consultan en
https://github.com/CrLs19/comparaprecios/actions.

La publicación inicial reúne el proyecto existente y las pruebas añadidas.


### Primera ejecución comprobada en GitHub Actions

- Ejecución: https://github.com/CrLs19/comparaprecios/actions/runs/43967277251
- Commit: `db5fc55bb0b3da0cdb8ebfd2a017da9741fa2bd4`.
- Fin de Maven: **16/11/2026, 17:10:11 (Lima)**.
- Resultado: **BUILD SUCCESS; 57 pruebas, 0 fallos, 0 errores, 0 omitidas**.
- Reportes: artefacto `pruebas-db5fc55bb0b3da0cdb8ebfd2a017da9741fa2bd4`
  disponible dentro de esa ejecución, con retención de 30 días.

El manifiesto anterior describe la ejecución local original. Git normaliza los
saltos de línea de `mvnw.cmd` y los restaura como CRLF al descargarlo, según
`.gitattributes`; no se cambió la lógica del lanzador. Para cambios posteriores,
consultar también la ejecución de Actions del nuevo commit.



## Ejecución con Java 25 y Spring Boot 4.1.3

- JDK **25.0.2**; Maven **3.9.9**; Spring Boot **4.1.3**; JaCoCo **0.8.16**.
- Sistema: Windows. Operación: **Maven `clean verify`** en las dos aplicaciones.
- Aplicación principal: **BUILD SUCCESS, 63 pruebas, 0 fallos, 0 errores**.
- ajuste-service: **BUILD SUCCESS, 26 pruebas, 0 fallos, 0 errores**.

| Clase (aplicación principal) | Casos |
|---|---:|
| IntegracionApiTest | 17 |
| ClienteHttpTest | 5 |
| BcrpAdapterResilienciaTest | 3 |
| OeceAdapterHttpTest | 3 |
| CalculadoraAjusteLimitesTest | 6 |
| CalculadoraAjusteTest | 2 |
| ClasificadorComparabilidadTest | 7 |
| ClasificadorLimitesTest | 7 |
| ExtractorModeloTest | 6 |
| OeceAdapterMapeoTest | 1 |
| AjusteRemotoTest | 6 |
| **Total** | **63** |

| Clase (ajuste-service) | Casos |
|---|---:|
| AjusteApiTest | 10 |
| ClienteHttpTest | 5 |
| BcrpAdapterResilienciaTest | 3 |
| CalculadoraAjusteLimitesTest | 6 |
| CalculadoraAjusteTest | 2 |
| **Total** | **26** |

Cobertura JaCoCo:
- Aplicación principal: líneas 579 de 630 (91,90 %); ramas 168 de 204 (82,35 %).
- ajuste-service: líneas 184 de 197 (93,40 %); ramas 44 de 56 (78,57 %).

La cobertura es menor que en la ejecución anterior porque desde entonces se agregó
el cliente del microservicio; con Java 17 se obtienen los mismos valores.

Con las dos aplicaciones encendidas y consultas reales a OECE y BCRP, la búsqueda
TONER con modelo TK-3432 devolvió el caso Ate (S/ 551,89 por unidad) con ajuste a
2026-10: IPC 588,44 y TC 504,67.

https://github.com/CrLs19/comparaprecios/actions/runs/46831775879
