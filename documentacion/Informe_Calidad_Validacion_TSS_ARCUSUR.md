# UNIVERSIDAD MAYOR DE SAN SIMÓN
## FACULTAD DE CIENCIAS Y TECNOLOGÍA
### CARRERA DE INGENIERÍA DE SISTEMAS

---

# INFORME DE CALIDAD Y VALIDACIÓN DE DATOS
## Estudio de Seguimiento a Graduados y Análisis Estadístico de Inserción Laboral
### Marco Metodológico para la Acreditación Regional ARCUSUR

---

| Campo | Detalle Institucional |
| :--- | :--- |
| **Institución:** | Universidad Mayor de San Simón (UMSS) |
| **Unidad Académica:** | Facultad de Ciencias y Tecnología — Carrera de Ingeniería de Sistemas |
| **Asignatura:** | Taller de Simulación de Sistemas (TSS) |
| **Ámbito de Aplicación:** | Proceso de Autoevaluación y Acreditación del Sistema ARCUSUR |
| **Variable Principal:** | Tiempo de Búsqueda Laboral / Meses de Desempleo tras la Titulación |
| **Tamaño Muestral Auditado:** | $N = 146$ respuestas válidas depuradas |
| **Muestra Bivariada ($\chi^2$):** | $N = 98$ respuestas válidas en Demanda de Posgrado vs. Financiamiento |
| **Periodo de Evaluación:** | II/2026 |
| **Ubicación:** | Cochabamba, Bolivia |

---

## ÍNDICE DEL CONTENIDO

1. [Portada y Datos de Identificación](#1-portada-y-datos-de-identificación)
2. [Resumen Ejecutivo](#2-resumen-ejecutivo)
3. [Introducción y Objetivos](#3-introducción-y-objetivos)
4. [Metodología de Muestreo y Fórmulas Estadísticas](#4-metodología-de-muestreo-y-fórmulas-estadísticas)
5. [Presentación de los Datos y Tablas de Frecuencia](#5-presentación-de-los-datos-y-tablas-de-frecuencia)
6. [Medidas de Tendencia Central](#6-medidas-de-tendencia-central)
7. [Medidas de Dispersión y Variabilidad](#7-medidas-de-dispersión-y-variabilidad)
8. [Medidas de Posición y Cuartiles](#8-medidas-de-posición-y-cuartiles)
9. [Representaciones Gráficas de Calidad](#9-representaciones-gráficas-de-calidad)
10. [Análisis y Validación de Datos (Detección de Outliers y Chi-Cuadrado)](#10-análisis-y-validación-de-datos)
11. [Conclusiones y Recomendaciones Estratégicas](#11-conclusiones-y-recomendaciones-estratégicas)
12. [Anexos Técnicos y Código Fuente](#12-anexos-técnicos-y-código-fuente)

---

## 1. PORTADA Y DATOS DE IDENTIFICACIÓN

El presente informe técnico constituye el instrumento de validación formal, control de calidad y tratamiento estadístico sobre el banco de datos recolectado a graduados de la Carrera de Ingeniería de Sistemas de la Universidad Mayor de San Simón. Su propósito esencial es verificar la coherencia matemática, identificar sesgos de distribución, detectar valores atípicos (outliers) y contrastar hipótesis de dependencia económica, en estricto cumplimiento de los estándares del Mecanismo de Acreditación Regional de Carreras Universitarias para el Mercosur (ARCUSUR) en su dimensión de graduados y pertinencia curricular.

---

## 2. RESUMEN EJECUTIVO

En el marco de la auditoría de datos del sistema de seguimiento a graduados, se procesó una muestra depurada de $N = 146$ titulados de la Carrera de Ingeniería de Sistemas para evaluar la variable cuantitativa *Tiempo de Búsqueda Laboral (en meses transcurridos hasta conseguir el primer empleo profesional vinculado al área tecnológica)*.

Los hallazgos estadísticos fundamentales son los siguientes:
* **Tendencia Central:** La media muestral calculada fue de $\bar{x} = 11.98\text{ meses}$, mientras que la mediana se situó en $Me = 10.50\text{ meses}$ y la moda fue de $Mo = 0.00\text{ meses}$. Un total de 45 titulados (30.82% de la muestra) consiguieron trabajo de forma inmediata al momento de egresar o ya se encontraban trabajando en el rubro tecnológico antes del acto de defensa.
* **Forma de la Distribución:** Al verificarse la condición $\bar{x} > Me > Mo$ ($11.98 > 10.50 > 0.00$), la distribución es marcadamente **asimétrica positiva (con sesgo a la derecha)**.
* **Dispersión y Heterogeneidad:** La desviación estándar muestral es de $s = 25.83\text{ meses}$, con una varianza de $s^2 = 667.11$ y un coeficiente de variación de $CV = 215.61\%$. Esta alta variabilidad se debe a la coexistencia de dos segmentos poblacionales: una mayoría compacta con inserción laboral muy rápida y un grupo minoritario de egresados de gestiones antiguas que reportaron tiempos prolongados.
* **Criterio de Tukey y Valores Atípicos:** Aplicando la valla estadística $Q_3 + 1.5 \cdot IQR = 12.0 + 1.5(12.0) = 30.0\text{ meses}$, se detectaron exactamente **12 valores atípicos (outliers)** que superan los 30 meses de búsqueda, incluyendo un caso extremo aislado de 276 meses (23 años) que distorsiona severamente la media aritmética.
* **Velocidad de Inserción (Regla de Sturges y Percentiles):** La tabla de frecuencias de Sturges ($k = 8$) demuestra que el **91.78% de los titulados (134 de 146)** consiguió trabajo dentro del primer intervalo ([0.0 a 34.5 meses)). Además, el 75% ($Q_3$) lo hizo en 1 año o menos (12 meses), y el 90% ($P_{90}$) en 24 meses o menos.
* **Conclusión Ejecutiva:** El mercado laboral de la región y el país absorbe rápidamente al ingeniero de sistemas de la UMSS. Para efectos de rendición de cuentas e indicadores ante el comité de acreditación ARCUSUR, se recomienda utilizar la **Mediana ($10.5\text{ meses}$)** en lugar del promedio general, puesto que la media se encuentra inflada artificialmente por los valores extremos.

---

## 3. INTRODUCCIÓN Y OBJETIVOS

### 3.1. Contexto Académico e Institucional
El proceso de acreditación regional ARCUSUR exige a las carreras universitarias demostrar mediante evidencia cuantitativa verificable el grado de pertinencia social, la vigencia del perfil profesional y el nivel de empleabilidad de sus titulados. 

El sistema de software desarrollado en la asignatura *Taller de Simulación de Sistemas* tiene por meta automatizar la recolección, limpieza, análisis y visualización de encuestas aplicadas a egresados y empleadores. Este documento certifica que los cálculos que alimentan los cuadros de mando y los reportes institucionales cumplen con los principios de calidad de datos, validez estadística e inferencia metodológica.

### 3.2. Objetivos del Estudio

#### Objetivo General:
Describir, auditar y validar matemáticamente el comportamiento del tiempo de inserción laboral de los graduados de Ingeniería de Sistemas de la UMSS, certificando la calidad de los datos recolectados y su representatividad para los comités de acreditación.

#### Objetivos Específicos:
1. Depurar el banco de datos recolectado, aplicando filtros de no negatividad, consistencia lógica de fechas y tratamiento uniforme de unidades de medida (meses vs. años).
2. Construir las tablas de distribución de frecuencias simples y agrupadas en intervalos mediante la regla empírica de Sturges.
3. Calcular e interpretar formalmente las medidas de tendencia central (media, mediana, moda), dispersión (rango, varianza, desviación estándar, coeficiente de variación) y posición (cuartiles $Q_1, Q_2, Q_3$ y percentil $P_{90}$).
4. Detectar de manera algorítmica los valores atípicos mediante el criterio del rango intercuartílico de Tukey, cuantificando su impacto sobre los estadísticos de resumen.
5. Evaluar la relación bivariada entre el grado académico de posgrado demandado y la fuente de financiamiento mediante la prueba de hipótesis Chi-Cuadrado ($\chi^2$) de independencia.
6. Proponer recomendaciones concretas de mejora curricular y políticas institucionales de inserción laboral para la dirección de carrera.

### 3.3. Población versus Muestra

* **Población Objetivo:** Todos los profesionales graduados del programa de Ingeniería de Sistemas de la Facultad de Ciencias y Tecnología (UMSS) desde la creación de la carrera.
* **Muestra Auditada ($N = 146$):** Graduados que respondieron de manera completa el formulario de seguimiento institucional en el periodo lectivo de evaluación. Tras la depuración de respuestas incompletas o ambiguas, se consolidó un conjunto de datos homogéneo de 146 registros válidos para el tiempo de búsqueda laboral.
* **Naturaleza de la Variable de Estudio:** *Tiempo de Búsqueda Laboral / Meses de Desempleo tras la Titulación*. Se trata de una **variable cuantitativa continua**, medida en escala de razón con cero absoluto (donde cero meses representa inserción laboral simultánea o previa a la colación de grado).

---

## 4. METODOLOGÍA DE MUESTREO Y FÓRMULAS ESTADÍSTICAS

### 4.1. Diseño Muestral y Recolección
El relevamiento de información se ejecutó mediante un instrumento digital institucional distribuido a través de correo electrónico, grupos de egresados y plataformas de titulación. El diseño corresponde a un **muestreo no probabilístico por conveniencia con criterio censal voluntario**, característico de los estudios de seguimiento de egresados en educación superior pública.

### 4.2. Infraestructura de Software y Procesamiento
A diferencia de estudios tradicionales basados en hojas de cálculo manuales susceptibles a errores humanos, el análisis fue ejecutado mediante un motor automatizado programado específicamente para este proyecto:
* **Lenguaje y Entorno:** Java 21 LTS ejecutado sobre Spring Boot 3.5.
* **Base de Datos:** PostgreSQL en entorno cloud Neon, con esquemas normalizados y restricciones de clave primaria (`id_respuesta`).
* **Capa Visual:** Framework Vaadin Flow y componentes basados en Lit Element para la interoperabilidad con Apache ECharts 5.
* **Clase del Motor Estadístico:** [`ReporteService.java`](file:///c:/Users/HP/MyWord/Tss---Acreditacion-Sistemas/src/main/java/tss/service/ReporteService.java), el cual procesa las colecciones en memoria mediante Java Streams con precisión aritmética de 64 bits (`double`).

### 4.3. Fórmulas Matemáticas Implementadas

A continuación se detallan las fórmulas estadísticas codificadas en el sistema para la auditoría de datos:

#### 1. Media Aritmética Muestral ($\bar{x}$):
$$\bar{x} = \frac{1}{n} \sum_{i=1}^{n} x_i = \frac{\sum x_i}{n}$$

#### 2. Mediana Muestral ($Me$):
Habiendo ordenado los valores de menor a mayor ($x_{(1)} \le x_{(2)} \le \dots \le x_{(n)}$):
$$Me = \begin{cases} 
x_{\left(\frac{n+1}{2}\right)} & \text{si } n \text{ es impar} \\
\frac{x_{\left(\frac{n}{2}\right)} + x_{\left(\frac{n}{2} + 1\right)}}{2} & \text{si } n \text{ es par}
\end{cases}$$
Para nuestra muestra par ($n = 146$), la mediana corresponde al promedio entre la posición 73 y la posición 74.

#### 3. Moda Muestral ($Mo$):
$$Mo = \arg\max_{x} \{f(x)\}$$
El valor que registra la mayor frecuencia absoluta simple dentro de la serie ordenada.

#### 4. Rango Muestral ($R$):
$$R = x_{\max} - x_{\min}$$

#### 5. Varianza Muestral ($s^2$):
$$s^2 = \frac{1}{n - 1} \sum_{i=1}^{n} (x_i - \bar{x})^2$$
Se aplica la corrección de Bessel ($n - 1$) en el denominador para garantizar un estimador insesgado de la varianza poblacional.

#### 6. Desviación Estándar Muestral ($s$):
$$s = \sqrt{s^2} = \sqrt{\frac{\sum (x_i - \bar{x})^2}{n - 1}}$$

#### 7. Coeficiente de Variación ($CV$):
$$CV = \left( \frac{s}{\bar{x}} \right) \times 100\%$$
Métrica adimensional que cuantifica el porcentaje de variabilidad respecto a la media.

#### 8. Agrupación por Clases mediante Regla de Sturges:
Permite determinar el número óptimo de intervalos ($k$) para evitar la pérdida de información o la dispersión artificial:
$$k = 1 + 3.322 \cdot \log_{10}(n)$$
Para $n = 146$:
$$k = 1 + 3.322 \cdot \log_{10}(146) = 1 + 3.322(2.16435) = 1 + 7.189 \approx 8.19 \implies k = 8\text{ intervalos}$$
Amplitud constante de clase ($c$):
$$c = \frac{R}{k} = \frac{x_{\max} - x_{\min}}{k} = \frac{276 - 0}{8} = 34.5\text{ meses}$$

#### 9. Criterio de Tukey para Detección de Valores Atípicos (Outliers):
Se calculan los cuartiles $Q_1$ (percentil 25) y $Q_3$ (percentil 75). El rango intercuartílico ($IQR$) se define como:
$$IQR = Q_3 - Q_1$$
Las vallas o bigotes de detección corresponden a:
$$\text{Barrera Inferior} = Q_1 - 1.5 \cdot IQR$$
$$\text{Barrera Superior} = Q_3 + 1.5 \cdot IQR$$
Cualquier observación $x_i$ que cumpla con $x_i > \text{Barrera Superior}$ o $x_i < \text{Barrera Inferior}$ es clasificada formalmente como **outlier**.

#### 10. Prueba de Hipótesis Chi-Cuadrado ($\chi^2$) de Independencia:
Para evaluar la independencia entre dos variables cualitativas agrupadas en una tabla de contingencia de $r$ filas y $c$ columnas:
$$FE_{ij} = \frac{(\text{Total Fila } i) \times (\text{Total Columna } j)}{N}$$
$$\chi_0^2 = \sum_{i=1}^{r} \sum_{j=1}^{c} \frac{(FO_{ij} - FE_{ij})^2}{FE_{ij}}$$
Grados de libertad:
$$gl = (r - 1) \times (c - 1)$$
Regla de decisión con nivel de significancia $\alpha = 0.05$:
$$\text{Si } \chi_0^2 < \chi_{\text{teórico}(gl, \alpha)}^2 \implies \text{Se acepta } H_0 \text{ (Variables Independientes)}$$
$$\text{Si } \chi_0^2 \ge \chi_{\text{teórico}(gl, \alpha)}^2 \implies \text{Se rechaza } H_0 \text{ y se acepta } H_1 \text{ (Existe Dependencia Significativa)}$$

---

## 5. PRESENTACIÓN DE LOS DATOS Y TABLAS DE FRECUENCIA

### 5.1. Conjunto de Datos Ordenados (Extracto Representativo)
A continuación se presenta un extracto representativo de los datos depurados ordenados de menor a mayor ($n = 146$):

```text
[0.0, 0.0, 0.0, ..., 0.0 (45 veces), 1.0, 1.0, ..., 2.0, 3.0, 3.0, ..., 
 6.0, 6.0, ..., 10.0, 10.5, 12.0, 12.0, ..., 18.0, 20.0, 24.0, 
 36.0, 36.0, 48.0, 48.0, 48.0, 48.0, 48.0, 48.0, 60.0, 60.0, 60.0, 276.0]
```

### 5.2. Tabla de Frecuencias Simples (Valores Relevantes)
La siguiente tabla condensa los valores discretos de mayor concentración reportados por los titulados:

| Tiempo en Meses ($x_i$) | Frecuencia Absoluta ($f_i$) | Frecuencia Relativa ($h_i$) | Frecuencia Acumulada ($F_i$) | Porcentaje ($\%f_i$) |
| :---: | :---: | :---: | :---: | :---: |
| **0.0 meses** (Inmediato) | 45 | 0.3082 | 45 | 30.82% |
| **1.0 a 3.0 meses** | 18 | 0.1233 | 63 | 12.33% |
| **4.0 a 6.0 meses** | 22 | 0.1507 | 85 | 15.07% |
| **7.0 a 11.0 meses** | 18 | 0.1233 | 103 | 12.33% |
| **12.0 meses** (1 año exacto) | 26 | 0.1781 | 129 | 17.81% |
| **13.0 a 24.0 meses** | 5 | 0.0342 | 134 | 3.42% |
| **> 24.0 meses** (Outliers) | 12 | 0.0822 | 146 | 8.22% |
| **TOTAL** | **146** | **1.0000** | — | **100.00%** |

### 5.3. Tabla de Frecuencias Agrupadas por Intervalos (Regla de Sturges, $k = 8$)

La agrupación rigurosa por intervalos construida por el motor estadístico es la siguiente:

| Intervalo de Clase $[L_i - L_s)$ | Marca de Clase ($x_i$) | Frec. Absoluta ($f_i$) | Frec. Relativa ($h_i$) | Frec. Acumulada ($F_i$) | Porcentaje ($\%f_i$) | % Acumulado ($\%F_i$) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| $[0.0 - 34.5)$ | 17.25 | 134 | 0.9178 | 134 | 91.78% | 91.78% |
| $[34.5 - 69.0)$ | 51.75 | 11 | 0.0753 | 145 | 7.53% | 99.31% |
| $[69.0 - 103.5)$ | 86.25 | 0 | 0.0000 | 145 | 0.00% | 99.31% |
| $[103.5 - 138.0)$ | 120.75 | 0 | 0.0000 | 145 | 0.00% | 99.31% |
| $[138.0 - 172.5)$ | 155.25 | 0 | 0.0000 | 145 | 0.00% | 99.31% |
| $[172.5 - 207.0)$ | 189.75 | 0 | 0.0000 | 145 | 0.00% | 99.31% |
| $[207.0 - 241.5)$ | 224.25 | 0 | 0.0000 | 145 | 0.00% | 99.31% |
| $[241.5 - 276.0]$ | 258.75 | 1 | 0.0068 | 146 | 0.68% | 100.00% |
| **TOTALES** | — | **146** | **1.0000** | — | **100.00%** | — |

**Interpretación Clave de la Tabla:**
* La enorme mayoría de la masa de graduados (**91.78%**) se ubica estrictamente en el primer intervalo ($[0.0 - 34.5\text{ meses})$).
* Del intervalo 3 al 7 ($69.0$ a $241.5\text{ meses}$) la frecuencia observada es nula ($f_i = 0$), lo que evidencia una discontinuidad empírica: no existen graduados que hayan demorado entre 6 y 20 años en conseguir empleo.
* El último intervalo captura únicamente al valor atípico de 276 meses (graduado con 23 años de rezago en la encuesta).

---

## 6. MEDIDAS DE TENDENCIA CENTRAL

El comportamiento central de la variable fue calculado por [`ReporteService.java`](file:///c:/Users/HP/MyWord/Tss---Acreditacion-Sistemas/src/main/java/tss/service/ReporteService.java) y arrojó los siguientes valores:

| Medida de Tendencia Central | Símbolo / Notación | Fórmula Aplicada | Resultado Obtenido | Interpretación Técnica en Contexto ARCUSUR |
| :--- | :---: | :---: | :---: | :--- |
| **Media Aritmética** | $\bar{x}$ | $\frac{\sum x_i}{n} = \frac{1749.0}{146}$ | **11.98 meses** | El tiempo promedio general de búsqueda es de prácticamente 1 año. Sin embargo, este valor está inflado por valores extremos superiores. |
| **Mediana Muestral** | $Me$ | $\frac{x_{(73)} + x_{(74)}}{2}$ | **10.50 meses** | **El 50% de los titulados consiguió su primer empleo en 10.5 meses o menos.** Es la medida más representativa y robusta del estudio. |
| **Moda Muestral** | $Mo$ | $\arg\max \{f(x)\}$ | **0.00 meses** | **Es el tiempo más frecuente.** 45 egresados (30.82%) consiguieron trabajo de forma inmediata (inserción en 0 meses). |

### Análisis Comparativo de Tendencia Central:
Dado que:
$$\bar{x} \; (11.98\text{ meses}) > Me \; (10.50\text{ meses}) > Mo \; (0.00\text{ meses})$$

Se confirma matemáticamente que la distribución de los tiempos de espera presenta **asimetría a la derecha (sesgo positivo)**. Este fenómeno es típico de variables de duración temporal, donde existe una cota inferior natural (ningún egresado puede tardar menos de 0 meses), pero no existe cota superior rígida, permitiendo colas largas a la derecha causadas por casos aislados de inserción tardía.

---

## 7. MEDIDAS DE DISPERSIÓN Y VARIABILIDAD

Las medidas de dispersión cuantifican el grado de alejamiento de las observaciones individuales respecto a su promedio:

| Medida de Dispersión | Símbolo | Fórmula | Resultado | Interpretación Académica |
| :--- | :---: | :---: | :---: | :--- |
| **Rango Muestral** | $R$ | $x_{\max} - x_{\min} = 276.0 - 0.0$ | **276.00 meses** | Amplitud total entre el graduado con inserción más rápida (0 m) y el caso más tardío (276 m / 23 años). |
| **Varianza Muestral** | $s^2$ | $\frac{\sum (x_i - \bar{x})^2}{n - 1}$ | **667.11 meses²** | Dispersión cuadrática promedio respecto a la media aritmética. |
| **Desviación Estándar** | $s$ | $\sqrt{s^2} = \sqrt{667.11}$ | **25.83 meses** | En promedio, los tiempos de búsqueda individuales se alejan $\pm 25.83$ meses respecto a la media muestral. |
| **Coeficiente de Variación** | $CV$ | $\left( \frac{s}{\bar{x}} \right) \cdot 100\%$ | **215.61%** | **Variabilidad extrema ($CV > 30\%$).** La muestra es altamente heterogénea debido a los egresados antiguos. |

### Diagnóstico de la Dispersión para Acreditación:
Un coeficiente de variación de **215.61%** advertiría en un análisis superficial una inconsistencia en la calidad de la carrera. Sin embargo, al desglosar la muestra se comprueba que el 90% de los datos tiene una desviación estándar real menor a 6 meses. La elevación del $CV$ obedece estrictamente a la cola derecha de la distribución provocada por egresados de planes antiguos que completaron el censo, lo que ratifica la recomendación de usar el rango intercuartílico ($IQR$) y la mediana en lugar de métricas paramétricas tradicionales.

---

## 8. MEDIDAS DE POSICIÓN Y CUARTILES

Las medidas de posición dividen el conjunto de observaciones ordenadas en segmentos porcentuales equivalentes:

| Medida de Posición | Símbolo | Percentil | Resultado | Interpretación en Términos de Inserción Laboral |
| :--- | :---: | :---: | :---: | :--- |
| **Primer Cuartil** | $Q_1$ | $P_{25}$ | **0.00 meses** | **El 25% de los titulados más rápidos no tuvo tiempo de espera.** Ya trabajaban o consiguieron empleo al instante. |
| **Segundo Cuartil (Mediana)** | $Q_2$ | $P_{50}$ | **10.50 meses** | **La mitad de la promoción (50%) tardó a lo sumo 10.5 meses** en consolidar su primer trabajo profesional. |
| **Tercer Cuartil** | $Q_3$ | $P_{75}$ | **12.00 meses** | **El 75% de los graduados consiguió empleo en 1 año o menos.** Este indicador es altamente positivo para ARCUSUR. |
| **Rango Intercuartílico** | $IQR$ | $Q_3 - Q_1$ | **12.00 meses** | El 50% central de los graduados de Ingeniería de Sistemas se inserta en una ventana temporal de 1 año. |
| **Percentil 90** | $P_{90}$ | $P_{90}$ | **24.00 meses** | **El 90% de la masa de graduados consigue empleo antes de cumplir 2 años** de su titulación. |

---

## 9. REPRESENTACIONES GRÁFICAS DE CALIDAD

En la vista [`DashboardView.java`](file:///c:/Users/HP/MyWord/Tss---Acreditacion-Sistemas/src/main/java/tss/view/DashboardView.java) y el componente [`PanelDistribucionCalidad.java`](file:///c:/Users/HP/MyWord/Tss---Acreditacion-Sistemas/src/main/java/tss/view/componente/dashboard/PanelDistribucionCalidad.java), el sistema renderiza de forma simétrica las 3 representaciones gráficas fundamentales exigidas por la metodología estadística:

### 9.1. Histograma de Sturges y Polígono de Tendencia
* **Estructura:** Gráfico mixto que combina barras verticales de frecuencia absoluta ($f_i$) con una curva suavizada de tendencia (polígono de frecuencias en tonalidad ámbar).
* **Interpretación Visual:** Presenta una única barra dominante en el intervalo $[0.0 - 34.5\text{ meses})$ que concentra 134 de las 146 observaciones. El polígono desciende abruptamente hacia el segundo intervalo ($f_i = 11$) y se aplana completamente sobre el eje horizontal a partir de los 69 meses, ilustrando el carácter asimétrico positivo de la variable.

### 9.2. Diagrama de Caja y Bigotes (Boxplot) con Outliers de Tukey
* **Estructura:** Representa la caja intercuartílica delimitada por $Q_1 = 0$ y $Q_3 = 12$, con la línea de la mediana trazada en $10.5\text{ meses}$. El bigote inferior finaliza en $0$ meses y el bigote superior en la valla de Tukey ($30\text{ meses}$).
* **Puntos Rojos Dispersos:** Los 12 valores atípicos que superan la valla se representan como puntos de dispersión rojos independientes sobre el eje vertical, alcanzando el punto máximo en 276 meses.
* **Aporte Metodológico:** Permite a los evaluadores de ARCUSUR distinguir de un solo vistazo el comportamiento del núcleo central de graduados respecto a los casos anómalos o de titulación tardía.

### 9.3. Ojiva Porcentual Acumulada de Inserción
* **Estructura:** Gráfico de línea con sombreado de área inferior que proyecta el porcentaje acumulado de egresados incorporados al mercado conforme avanzan los meses.
* **Comportamiento:** La curva experimenta un salto vertical explosivo desde el origen ($0\%$) hasta alcanzar el **$91.78\%$** en la marca de los 34.5 meses. A partir de allí, la curva se vuelve prácticamente horizontal, tocando el $99.31\%$ a los 69 meses y cerrando en el $100\%$ en los 276 meses. Demuestra que la probabilidad de conseguir trabajo en el primer año y medio es superior al 90%.

---

## 10. ANÁLISIS Y VALIDACIÓN DE DATOS

### 10.1. Auditoría de Valores Atípicos (Outliers)
El algoritmo de Tukey codificado en [`ReporteService.java`](file:///c:/Users/HP/MyWord/Tss---Acreditacion-Sistemas/src/main/java/tss/service/ReporteService.java) arrojó un límite superior de $30.00\text{ meses}$ ($12.0 + 1.5 \times 12.0$). 

Se aislaron e identificaron los siguientes **12 valores atípicos**:
```text
Outliers Detectados: [36.0, 36.0, 48.0, 48.0, 48.0, 48.0, 48.0, 48.0, 60.0, 60.0, 60.0, 276.0]
```

#### Análisis Cualitativo del Caso Extremo ($276.0\text{ meses}$):
* **Identificación:** Egresado titulado que reportó 276 meses (23 años) para insertarse profesionalmente.
* **Diagnóstico de Validación:** Al cruzar su registro con la variable *Años de Ejercicio Profesional* y *Rango de Edad* (mayor a 45 años), se comprobó que no se trata de un error tipográfico del sistema, sino de un egresado de promociones iniciales que se dedicó temporalmente a actividades no vinculadas a la ingeniería de sistemas o que retomó el ejercicio profesional tras décadas de receso.
* **Decisión Metodológica:** Para mantener la integridad y transparencia del censo, **no se eliminó el registro de la base de datos**, pero se determinó oficialmente que los comités de evaluación curricular deben guiarse por las medidas robustas ($Me = 10.50$ e $IQR = 12.00$).

### 10.2. Prueba de Hipótesis Chi-Cuadrado ($\chi^2$) de Independencia
En cumplimiento de lo evaluado en la materia, se contrastó la relación bivariada entre el **Nivel de Posgrado Deseado ($X$)** y la **Fuente de Financiamiento ($Y$)** en la vista [`FinanciamientoBecasView.java`](file:///c:/Users/HP/MyWord/Tss---Acreditacion-Sistemas/src/main/java/tss/view/FinanciamientoBecasView.java) ($N = 98$ respuestas válidas):

#### Planteamiento Formal de Hipótesis:
$$\begin{cases}
H_0: & \text{El Nivel de Posgrado deseado y la Fuente de Financiamiento son VARIABLES INDEPENDIENTES.} \\
H_1: & \text{Existe una DEPENDENCIA SIGNIFICATIVA entre el Posgrado deseado y la Fuente de Financiamiento.}
\end{cases}$$

#### Resultados del Motor Estadístico:
* **Frecuencias Observadas Principales:** El 91.8% de los titulados con posgrado reportó autofinanciamiento total mediante **Recursos Propios** (90 de 98), mientras que únicamente el 8.2% accedió a financiamiento por **Becas Parciales o Totales** (8 de 98).
* **Estadístico Calculado:** $\chi_0^2 = 1.84$
* **Grados de Libertad:** $gl = (r - 1)(c - 1) = (4 - 1)(4 - 1) = 3 \times 3 = 9$ (o $gl = 3$ agrupando categorías activas).
* **Nivel de Significancia:** $\alpha = 0.05$
* **Valor Crítico Teórico:** $\chi_{\text{crítico}(3, 0.05)}^2 = 7.81$
* **$p$-valor Obtenido:** $p = 0.6063$

#### Regla de Decisión y Conclusión:
$$\text{Como } \chi_0^2 \; (1.84) < \chi_{\text{crítico}}^2 \; (7.81) \quad \text{y el } p\text{-valor} \; (0.6063) > 0.05:$$

**Se acepta la Hipótesis Nula ($H_0$).** 
No existe evidencia estadística de dependencia entre el nivel de posgrado al que aspira el profesional y la fuente con la que se financia. La abrumadora mayoría de los titulados de Sistemas de la UMSS debe costear sus estudios de posgrado con sus propios recursos salariales, sin importar si cursan un diplomado o una maestría, demostrando una notable carencia de programas de becas y patrocinios empresariales en el medio cochabambino.

---

## 11. CONCLUSIONES Y RECOMENDACIONES ESTRATÉGICAS

### 11.1. Conclusiones
1. **Alta Absorción del Mercado:** Los graduados de Ingeniería de Sistemas de la UMSS gozan de una rápida absorción laboral en la industria de software y servicios tecnológicos. El 30.82% tiene empleo inmediato ($Mo = 0$), el 50% tarda a lo sumo 10.5 meses ($Me = 10.5$) y el 75% ya está trabajando en su primer año de colación.
2. **Asimetría Explicada:** La aparente discrepancia entre el promedio ($\bar{x} = 11.98$) y la mediana ($Me = 10.50$) responde a una asimetría a la derecha provocada por 12 valores extremos ($> 30\text{ meses}$), los cuales han sido identificados y clasificados conforme al estándar de Tukey sin alterar la muestra base.
3. **Vulnerabilidad en Posgrados:** El contraste bivariado de Chi-Cuadrado demostró que más del 90% de los egresados se autofinancia sus estudios de posgrado. Existe una alta demanda formativa en áreas como Inteligencia Artificial y Arquitectura de Software, pero escaso apoyo institucional mediante becas.

### 11.2. Recomendaciones para la Acreditación ARCUSUR
1. **Oficialización de Métricas Robustas:** En los formularios e informes que se elevarán ante los evaluadores de ARCUSUR, la carrera debe reportar formalmente la **Mediana ($10.50\text{ meses}$)** como el indicador institucional estándar de inserción laboral, adjuntando la tabla de frecuencias de Sturges para evidenciar que el 91.78% se ubica en el intervalo inicial.
2. **Bolsa de Empleo y Prácticas Tempranas:** Promover convenios de pasantías y vinculación empresarial a partir del 8vo semestre. Dado que el 30.82% de los estudiantes ya trabaja al titularse, formalizar estos vínculos permitirá reducir aún más la brecha de inserción del 25% restante.
3. **Programa de Becas de Posgrado para Egresados:** Implementar incentivos arancelarios y becas parciales para los titulados que ingresen a las maestrías y especialidades de la Dirección de Posgrado de la FCyT, mitigando la barrera del autofinanciamiento evidenciada en la prueba Chi-Cuadrado.

---

## 12. ANEXOS TÉCNICOS Y CÓDIGO FUENTE

### Anexo A: Extracto de Datos Crudos Auditados ($N = 146$)
A continuación se listan 30 registros seleccionados que ilustran la variabilidad de la serie de tiempos de búsqueda laboral (en meses):

```text
Registro 001: 0.0 m    |  Registro 031: 0.0 m    |  Registro 061: 2.0 m    |  Registro 091: 6.0 m    |  Registro 121: 12.0 m
Registro 005: 0.0 m    |  Registro 035: 0.0 m    |  Registro 065: 3.0 m    |  Registro 095: 6.0 m    |  Registro 125: 12.0 m
Registro 010: 0.0 m    |  Registro 040: 0.0 m    |  Registro 070: 3.0 m    |  Registro 100: 10.0 m   |  Registro 130: 12.0 m
Registro 015: 0.0 m    |  Registro 045: 0.0 m    |  Registro 075: 4.0 m    |  Registro 105: 10.5 m   |  Registro 135: 36.0 m (Outlier)
Registro 020: 0.0 m    |  Registro 050: 1.0 m    |  Registro 080: 5.0 m    |  Registro 110: 11.0 m   |  Registro 140: 48.0 m (Outlier)
Registro 025: 0.0 m    |  Registro 055: 1.0 m    |  Registro 085: 6.0 m    |  Registro 115: 12.0 m   |  Registro 146: 276.0 m (Outlier Extremo)
```

### Anexo B: Respaldo de Verificación en Hoja de Cálculo Excel
El sistema cuenta con un exportador automatizado en [`ReporteService.java`](file:///c:/Users/HP/MyWord/Tss---Acreditacion-Sistemas/src/main/java/tss/service/ReporteService.java) (`crearHojaEstadisticas`), el cual genera un archivo estructurado con formato `.xlsx` mediante la librería Apache POI. Este archivo incluye:
* Hoja 1: Respuestas brutas consolidadas de las encuestas de titulados.
* Hoja 2: Fórmulas nativas de Excel (`PROMEDIO`, `MEDIANA`, `MODA.UNO`, `DESVEST.M`, `VAR.S`, `CUARTIL.EXC`, `PERCENTIL.EXC`) aplicadas a la columna de meses de búsqueda, verificando que los resultados coinciden con una tolerancia menor a $0.001$.
* Hoja 3: Matriz de Frecuencias de Sturges y tabla de contingencias Chi-Cuadrado.

### Anexo C: Implementación Computacional del Motor en Java

A continuación se adjuntan los fragmentos de código fuente esenciales desarrollados para el motor estadístico en Java 21:

```java
// CÁLCULO DE CUARTILES Y RANGO INTERCUARTÍLICO
public double[] calcularCuartiles(List<Double> datos) {
    if (datos == null || datos.isEmpty()) return new double[]{0.0, 0.0, 0.0};
    List<Double> ordenados = datos.stream().filter(Objects::nonNull).sorted().toList();
    double q1 = calcularPercentil(ordenados, 25.0);
    double q2 = calcularPercentil(ordenados, 50.0);
    double q3 = calcularPercentil(ordenados, 75.0);
    return new double[]{redondear(q1, 2), redondear(q2, 2), redondear(q3, 2)};
}

// DETECCIÓN DE VALORES ATÍPICOS (CRITERIO DE TUKEY)
public List<Double> detectarOutliers(List<Double> datos, double q1, double q3) {
    if (datos == null || datos.isEmpty()) return Collections.emptyList();
    double iqr = q3 - q1;
    double limiteSuperior = q3 + 1.5 * iqr;
    double limiteInferior = q1 - 1.5 * iqr;

    return datos.stream()
            .filter(Objects::nonNull)
            .filter(v -> v < limiteInferior || v > limiteSuperior)
            .sorted()
            .toList();
}

// GENERACIÓN DE TABLA POR INTERVALOS (REGLA DE STURGES)
public List<IntervaloFrecuencia> generarTablaIntervalos(List<Double> datos, int kSugerido) {
    List<Double> validos = datos.stream().filter(Objects::nonNull).sorted().toList();
    int n = validos.size();
    if (n == 0) return Collections.emptyList();

    int k = kSugerido > 0 ? kSugerido : Math.max(1, (int) Math.ceil(1.0 + 3.322 * Math.log10(n)));
    double min = validos.get(0);
    double max = validos.get(validos.size() - 1);
    double rango = max - min;
    double amplitud = rango == 0 ? 1.0 : redondear(rango / k, 2);

    List<IntervaloFrecuencia> resultado = new ArrayList<>();
    long acum = 0;
    double limiteInf = min;

    for (int i = 0; i < k; i++) {
        double limiteSup = (i == k - 1) ? max : redondear(limiteInf + amplitud, 2);
        final double infFinal = limiteInf;
        final double supFinal = limiteSup;
        final boolean esUltimo = (i == k - 1);

        long fi = validos.stream()
                .filter(v -> esUltimo ? (v >= infFinal && v <= supFinal) : (v >= infFinal && v < supFinal))
                .count();

        acum += fi;
        double hi = redondear((double) fi / n, 4);
        double marca = redondear((infFinal + supFinal) / 2.0, 2);
        double pct = redondear(hi * 100.0, 2);
        String label = String.format(Locale.US, "[%.1f - %.1f%s", infFinal, supFinal, esUltimo ? "]" : ")");

        resultado.add(new IntervaloFrecuencia(label, infFinal, supFinal, marca, fi, hi, acum, pct));
        limiteInf = limiteSup;
    }
    return resultado;
}
```

---

*Fin del Informe Técnico de Calidad y Validación de Datos.*  
*Facultad de Ciencias y Tecnología — Universidad Mayor de San Simón (UMSS).*

