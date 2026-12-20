# Registro de Correcciones Aplicadas — Plan de Mejoras (Grupo 18)

Este documento resume las correcciones implementadas en el sistema web **Spring Boot + Vaadin** conforme a los 17 casos del *Plan de Mejoras* (PM-01 a PM-17).

## 1. Casos Críticos (Prioridad 1)

- **PM-03 (C2 I2.6 — Confidencialidad de las respuestas)**:
  - Se creó `PrivacidadService`, que redacta automáticamente correos electrónicos, teléfonos y enlaces personales de LinkedIn en textos libres y comentarios (`[correo oculto]`, `[teléfono oculto]`, `[enlace personal oculto]`).
  - Las tablas públicas (`TablaRespuestas`, `TablaEmpleadores`) y las exportaciones públicas (`exportarExcel()`, `exportarCsv()`) omiten por completo `nombre`, `correoRegistro`, `emailContacto`, `telefonoContacto` y `linkedin`, conservando el total exacto de respuestas.
- **PM-12 (C4 I4.8 — Duplicados y conservación de registros)**:
  - Se eliminaron las sentencias destructivas `DELETE FROM ...` de `CsvTituladosImportService`, `ExcelTituladosImportService` y `CsvEmpleadoresImportService`.
  - Se agregó `codigo_respuesta` único (y `codigo_empresa` único en empleadores). Si un código ya existe en la BD o se repite en el archivo, se omite sin borrar ni sobrescribir datos previos y se notifica al usuario.
  - La inserción se ejecuta dentro de `@Transactional(rollbackFor = Exception.class)` con `setRollbackOnly()` ante cualquier fallo para conservar intacta la base anterior.
- **PM-13 (C4 I4.9 — Consentimiento y acceso a los contactos)**:
  - Se integró **Spring Security** con Vaadin 25 (`SecurityConfig`, `SecurityService`, `LoginView`) y rol `ADMIN` configurable mediante variables de entorno (`ADMIN_USERNAME` / `ADMIN_PASSWORD`).
  - En `SeccionContacto`, se incorporó un aviso de privacidad y una casilla de consentimiento **desmarcada por defecto**. Se permite enviar la encuesta sin marcarla; los contactos solo se guardan si hay autorización explícita (`autoriza_contacto = true`).
  - Las vistas públicas son anónimas (`@AnonymousAllowed`) y las descargas autorizadas (`exportarExcelAutorizado`, `exportarCsvAutorizado`) lanzan `AccessDeniedException` sin autorización.

## 2. Casos de Identificación, Formulario y Análisis

- **PM-01 (C1 I1.4)**: `RespuestaEmpleador` incorpora `codigo_empresa`, `nit`, `ubicacion` y `dominio_web`, visibles en `TablaEmpleadores` y en el formulario web.
- **PM-02 (C1 I1.7)**: `RespuestaEmpleador` incorpora `area_referente`. `PrivacidadService.sanitizarAreaReferente(...)` muestra solo el área o cargo; si falta o contiene correo/teléfono, muestra **`Área no informada`**.
- **PM-04 (C2 I2.7)**: `RespuestaEmpleador` incorpora `estado_encuesta` (`Respondida`, `Invitación recibida`, `Pendiente de respuesta`, `No contactada`), `numero_anexo` y `observacion_respaldo` para distinguir contacto de encuesta respondida. *(Nota: los comprobantes físicos/imágenes de anexos deben adjuntarse y numerarse en el informe documental).*
- **PM-05 (C3 I3.6)**: `ReporteService.calcularCaracterizacionEmprendimientos(...)` y `PerfilEmpleabilidadView` desglosan **origen**, **tipo de entregable** y **satisfacción**, mostrando `Válidos`, `% sobre válidos`, `En blanco`, `No aplica` y total de emprendedores.
- **PM-06 (C4 I4.2)**: Se habilitó el formulario web completo en `EncuestaTituladoView` (`/`) con campos numéricos (`anio_egreso`, `anios_vida_profesional`, `anios_desempleo`) y listas cerradas (`ocupacion`, `sector`) compartidas con el importador CSV vía `EncuestaCatalogos`.
- **PM-07 (C4 I4.3)**: Preguntas separadas para *¿Qué posgrado cursó?* (`SeccionFormacion`) y *¿Qué posgrado le gustaría cursar?* (`SeccionIntereses`), con selección jerárquica nivel → áreas disponibles. Al cambiar el nivel, si el área previa no corresponde, se limpia y se pide elegir otra.
- **PM-08 (C4 I4.4)**: Financiamiento separado para posgrado cursado y futuro. Si se selecciona beca parcial, se habilita el campo *¿Cómo cubrió el resto?*. En los conteos por fuente figuran ambas fuentes mientras el total de participantes aumenta en uno.
- **PM-09 (C4 I4.5)**: Escalas Likert 1 a 4 implementadas con `RadioButtonGroup` ordenadas y sin opción preseleccionada. Se conserva código numérico y texto en importación y exportación.
- **PM-10 (C4 I4.6)**: Validaciones compartidas (`EncuestaCatalogos`) en el formulario Vaadin y en los importadores Spring Boot. Se verifican columnas obligatorias y campos numéricos antes de guardar, con mensajes claros indicando fila, campo y corrección.
- **PM-11 (C4 I4.7)**: Ramificación condicional en `SeccionLaboral` según situación laboral. Al cambiar de opción, se ocultan y limpian únicamente las respuestas de los bloques que dejan de aplicar (y no se crea `RespuestaEmprendedor` si no corresponde).
- **PM-14 (C4 I4.10)**: Normalización de encabezados (mayúsculas, tildes, espacios, puntuación), detección de columnas desconocidas, conservación de respuestas originales y diálogo `DialogoPrevisualizacionImportacion` con conteo de filas válidas, duplicadas, rechazadas y vacías antes de confirmar.
- **PM-15 (C4 I4.12)**: Selector de dos variables categóricas en `FinanciamientoBecasView`, frecuencias observadas (O) y esperadas (E), `χ²`, `gl`, `p-valor` y aplicación automática del **criterio de Cochran** (`alguna E < 1` o `≥ 20% < 5`), mostrando advertencia y evitando conclusiones automáticas cuando falla.
- **PM-16 (C4 I4.14)**: Filtros por situación laboral y rango de años de experiencia en `DashboardView`, contador *Mostrando X de Y titulados*, actualización dinámica de KPIs, gráficos y tabla, y botón **Quitar filtros**.
- **PM-17 (C5 I5.1)**: Cálculos estadísticos realizados en precisión completa (redondeo solo al mostrar), varianza muestral explicitada (`s²`, denominador `n - 1`), regla de atípicos de Tukey (`Q₃ + 1.5·IQR`), registros excluidos visibles en UI y Excel, y eliminación de cifras fijas en `PanelDistribucionCalidad`.

## 3. Reconciliación Numérica Detectada (PM-17)

El sistema tenía textos fijos en `PanelDistribucionCalidad.java` provenientes del CSV de 148 filas (`encuesta_titulados_limpio_v2.csv`), mientras que la evaluación se realizó con el CSV de 184 filas (`encuesta_titulados_184.csv`):

| Archivo fuente | Registros | Válidos (`desempleo`) | Media (meses) | Mediana (meses) | Varianza muestral `s²` (meses²) | Outliers Tukey (> 30 m) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `encuesta_titulados_limpio_v2.csv` | 148 | 146 | 11.98 | 10.50 | 667.11 | 12 |
| `encuesta_titulados_184.csv` | 184 | 182 | 12.53 | 12.00 | 593.37 | 16 |

Al eliminar los valores fijos en `PanelDistribucionCalidad.java`, el tablero siempre coincide con la base real cargada en PostgreSQL.

> **Pendiente fuera del código fuente:** Verificar en el archivo Excel/Word original de la Actividad 3 el origen de los valores `488,93` vs. `460,93` (no existen en el código ni en los `.md` del repositorio), y actualizar la planilla grupal de empresas y anexos numerados (PM-01, PM-04) para que coincidan con los códigos `EMP-XXX` del sistema.
