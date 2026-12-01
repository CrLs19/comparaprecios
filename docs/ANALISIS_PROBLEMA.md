# Análisis del problema

Rama: `entrega/analisis-problema` · Responsable: Luis Alberto Castro Loayza

## Por qué los precios históricos no se usan

En el estudio de mercado de un bien, logística arma el valor estimado con cotizaciones,
precios de internet y precios de contratos anteriores del Estado. Estos últimos son los
más confiables porque son compras reales, pero son los más difíciles de usar: hay que
revisar proceso por proceso para saber si se compró lo mismo.

Los datos son públicos (Portal de Contrataciones Abiertas de la OECE, formato OCDS).
El problema no es que falten datos, sino que la mayoría no se puede comparar directamente.

## Muestra revisada

Consulta del 6 de septiembre de 2026, 40 procesos de compra de tóner.

| Hallazgo | Resultado |
|---|---|
| Procesos utilizables como antecedente | 14 de 40 (35 %) |
| Ítems que publican precio unitario | 0 de 46 |
| Procesos que exigían abrir bases o pliego | 26 |
| Tiempo estimado de revisión manual de esos 26 | entre 3 y 7 horas (estimación propia) |
| Búsqueda «TK-3432 NEGRO» en el portal | 1 931 resultados |
| Búsqueda «TK3432» en el portal | 0 resultados |

Motivos más comunes para no usar un proceso:

- Paquetes mixtos: tóner junto con tintas, papel o útiles.
- Varios modelos dentro de un mismo ítem.
- Descripción sin código de modelo.
- Cantidad 1 o ausente, que puede ser un lote.

## Caso Ate

Municipalidad Distrital de Ate – Vitarte, tóner TK3432, julio de 2024:
136 unidades por S/ 75 056,00, es decir S/ 551,89 por unidad.

Llevado a junio de 2026:

| Criterio | Monto |
|---|---|
| Según IPC Lima Metropolitana (PN38705PM) | S/ 582,36 |
| Según tipo de cambio promedio (PN01207PM) | S/ 499,38 |
| Diferencia | S/ 82,98 (16,6 %) |

El mismo precio da dos resultados distintos según el criterio. Por eso la aplicación
muestra las dos referencias y no una sola cifra.

## Qué tiene que resolver la aplicación

1. Buscar los procesos en la OECE en línea.
2. Decir cuáles sirven, cuáles hay que revisar y cuáles no, con el motivo.
3. Calcular el precio unitario solo cuando es válido (un ítem homogéneo con cantidad).
4. Actualizar el precio con IPC y con tipo de cambio del BCRP.
5. Dejar el enlace al registro original para verificar.
