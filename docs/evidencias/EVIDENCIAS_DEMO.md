# Evidencias de Demostración en Dispositivo Físico — Kairós v1.0

Guía de capturas y pruebas en dispositivo Android físico para presentar en salón de clase y anexar al **Reporte Final (PDF)**.

> **Instrucción:** Coloca tus capturas de pantalla en esta misma carpeta (`docs/evidencias/`) con los nombres sugeridos abajo y verifica cada casilla antes de la entrega.

---

## Checklist de Evidencias Requeridas por la Rúbrica

| # | Flujo a demostrar en el celular físico | Qué debe verse en la captura | Archivo sugerido | Estado |
| :-: | :--- | :--- | :--- | :-: |
| 1 | **Creación y validación de tarea** | Intento sin título mostrando validación + tarea creada con título, notas, fecha y prioridad | `01_crear_validar_tarea.png` | [ ] |
| 2 | **Estados Kanban y edición** | Cambio de estado (*Por hacer → En proceso → Terminada*) y pantalla de detalle editada | `02_kanban_y_edicion.png` | [ ] |
| 3 | **Papelera y recuperación** | Tarea enviada a papelera con barra *Deshacer* y restaurada correctamente | `03_papelera_recuperacion.png` | [ ] |
| 4 | **Persistencia con Room tras reiniciar** | Cierre total de la app desde recientes y reapertura mostrando las mismas tareas intactas | `04_persistencia_room_reinicio.png` | [ ] |
| 5 | **Preferencias con DataStore** | Cambio de tema/paleta, modo oscuro o idioma conservado tras reiniciar la app | `05_datastore_preferencias.png` | [ ] |
| 6 | **Retrofit HTTP — Caso feliz** | Conexión exitosa (`Buscar PC (Wi-Fi)` / `Probar IP`), usuario registrado y tareas sincronizadas en `TodoListServer` | `06_retrofit_exito.png` | [ ] |
| 7 | **Retrofit HTTP — Caso de error / sin conexión** | Servidor apagado o sin Wi-Fi mostrando mensaje de error claro sin cerrar la app ni perder tareas locales | `07_retrofit_error_sin_red.png` | [ ] |
| 8 | **Sensores físicos (3 sensores)** | Pestaña **Configuración → Sensores** mostrando Acelerómetro (3 agitados), lectura de **lux** en vivo (`TYPE_LIGHT`) y estado de Proximidad (`TYPE_PROXIMITY`) | `08_panel_sensores.png` | [ ] |
| 9 | **Pruebas unitarias automatizadas** | Resultado `BUILD SUCCESSFUL` de `.\gradlew.bat testDebugUnitTest` | `09_pruebas_unitarias.png` | [ ] |
| 10 | **Instalación en dispositivo físico** | Ícono de **Kairós** instalado en el launcher del teléfono físico y APK generado (`app-debug.apk`) | `10_app_instalada_fisico.png` | [ ] |

---

## Comando para ejecutar toda la suite de pruebas unitarias
```powershell
.\gradlew.bat testDebugUnitTest
```
Incluye:
- `ExampleUnitTest.kt`: parser inteligente NLP, puntaje inteligente, Room entities, Retrofit, PBKDF2, widgets y traducciones a 24 idiomas.
- `MotionSensorsUnitTest.kt`: pruebas dedicadas del Acelerómetro (reposo, sensibilidades y cooldown), Sensor de Luz Ambiental (histéresis anti-parpadeo) y Sensor de Proximidad.
