# ComparaPrecios Perú

Proyecto de Arquitectura Orientada al Servicio, UTP, sección 20076.
Consulta antecedentes de compra de tóner en OECE, aplica reglas de comparabilidad
y calcula referencias separadas de ajuste con IPC y tipo de cambio del BCRP.

[Repositorio](https://github.com/CrLs19/comparaprecios) ·
[Pruebas en GitHub Actions](https://github.com/CrLs19/comparaprecios/actions)

## Tecnología de esta entrega

- Java 17, Spring Boot 3.3.5 y Maven 3.9.9.
- Spring MVC, validación Jakarta y Spring Data JPA.
- H2 en memoria para desarrollo; perfil PostgreSQL configurable.
- Interfaz HTML y JavaScript.

La aplicación principal (puerto 8080) consulta a OECE. En el modo predeterminado
(`ajuste.modo=remoto`), delega los ajustes por HTTP al microservicio
`ajuste-service` (puerto 8081), que consulta al BCRP. El contrato y el
comportamiento ante fallos se describen en la [guía del microservicio](docs/MICROSERVICIO.md).

## Ejecutar la aplicación y el microservicio

Instalar un **JDK 17** y comprobar `java -version` y `javac -version`.
Abrir dos terminales en la raíz del repositorio. El wrapper descarga Maven y
las dependencias en la primera compilación.

| Terminal | PowerShell en Windows | Bash en Linux, macOS o Git Bash |
|---|---|---|
| 1. Iniciar el microservicio de ajuste | `cd ajuste-service` y luego `.\mvnw.cmd spring-boot:run` | `cd ajuste-service && bash ./mvnw spring-boot:run` |
| 2. Iniciar la aplicación principal | `.\mvnw.cmd spring-boot:run` | `bash ./mvnw spring-boot:run` |

Mantener ambas terminales abiertas. Comprobar el arranque del microservicio en
[su endpoint de estado](http://localhost:8081/api/v1/estado) y abrir la
[interfaz de ComparaPrecios](http://localhost:8080).

### Si BCRP devuelve un error de certificado en Windows

Un mensaje `PKIX path building failed` indica que Java no pudo establecer una
cadena de confianza para el certificado recibido. El origen concreto requiere
revisar los certificados y la conexión del equipo. La aplicación conserva los
precios originales y avisa que no pudo ajustarlos.

Para comprobar la confianza de Java en los certificados de Windows, detener con
`Ctrl+C` el proceso que consulta al BCRP y reiniciarlo desde su carpeta. En
modo remoto, ejecutar el siguiente comando en Git Bash desde `ajuste-service/`.
Si se configuró `ajuste.modo=local`, ejecutarlo desde la raíz para reiniciar la
aplicación principal.

```bash
bash ./mvnw spring-boot:run "-Dspring-boot.run.jvmArguments=-Djavax.net.ssl.trustStoreType=Windows-ROOT -Djavax.net.ssl.trustStore=NONE"
```

Esta opción usa las autoridades de confianza de Windows y mantiene la validación
HTTPS. Solo corresponde a Windows; no se configura en el workflow de Linux.
Volver a buscar en la página y comprobar tanto las columnas de ajuste como la
terminal. Su resultado en el equipo donde se reportó el error sigue pendiente.

## Ejecutar las pruebas

Cada aplicación tiene su propio proyecto Maven. Desde la raíz, ejecutar
ambas verificaciones en PowerShell:

```powershell
.\mvnw.cmd -B -ntp clean verify
cd ajuste-service
.\mvnw.cmd -B -ntp clean verify
```

En Bash, desde la raíz:

```bash
bash ./mvnw -B -ntp clean verify
(cd ajuste-service && bash ./mvnw -B -ntp clean verify)
```

En Windows, `probar.cmd` ejecuta las pruebas de la aplicación principal,
guarda su registro y abre el reporte al terminar correctamente.
Los resultados se guardan dentro de cada proyecto:

- `target/surefire-reports/`: casos ejecutados, fallos y errores.
- `target/site/jacoco/index.html`: cobertura de código.
- `target/pruebas-api/` de la aplicación principal: respuestas generadas por tres pruebas de integración.

Las pruebas automáticas usan respuestas HTTP simuladas y los JSON del ZIP
original. No consultan OECE ni BCRP en línea. El controlador, el negocio,
los adaptadores y la persistencia H2 sí se ejecutan en la prueba de integración.
Ver `docs/PRUEBAS.md` y `docs/RESULTADOS.md`.

## GitHub

`docs/GITHUB.md` explica cómo clonar el repositorio y trabajar por ramas.
El workflow `.github/workflows/pruebas.yml` ejecuta `clean verify` con Java 17
para cada aplicación al recibir un push o un pull request, y conserva sus
reportes como artefactos separados.
El estado de cada ejecución se consulta en Actions. Los resultados locales
incluidos se identifican por separado en `docs/RESULTADOS.md`.

## API propia

| Método | Ruta | Propósito |
|---|---|---|
| GET | `/api/v1/antecedentes?termino=TONER&modelo=TK-3432&desde=2024&hasta=2026` | Buscar, clasificar y ajustar |
| GET | `/api/v1/antecedentes/{ocid}` | Consultar un proceso |
| GET | `/api/v1/ajustes?monto=551.89&origen=2024-07&destino=2026-06` | Obtener las dos referencias de ajuste |
| GET | `/api/v1/consultas` | Consultar las últimas 20 búsquedas |

La colección `docs/ComparaPrecios.postman_collection.json` sirve para comprobar
la aplicación encendida. Las consultas de búsqueda, detalle y ajuste requieren
acceso a las fuentes externas. Los ejemplos no garantizan disponibilidad actual.

## PostgreSQL (opcional)

Crear la base previamente y configurar las credenciales en la terminal:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/comparaprecios"
$env:DB_USER = "postgres"
$env:DB_PASSWORD = "TU_CLAVE_LOCAL"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=postgres
```

La contraseña no está incluida en el repositorio. H2 pierde su contenido al
cerrar la aplicación. Estas pruebas no validan PostgreSQL ni persistencia tras reinicio.

## Alcance de los resultados

Un caso utilizable permite dividir monto adjudicado entre cantidad. Los estados
revisión y descartado conservan sus motivos. Los ajustes IPC y TC son referencias
distintas: sus extremos no constituyen un intervalo de confianza ni una cotización.
Las limitaciones detectadas y las correcciones de esta revisión están en `docs/PRUEBAS.md`.
