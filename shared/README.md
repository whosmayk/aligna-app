# shared/

Datos comunes de Android e iOS. No contiene código de plataforma.

| Carpeta | Contenido | Cómo se edita |
|---|---|---|
| `animations/` | Animación de cada ejercicio | `tools/animations/generate.py` |
| `catalog/exercises.json` | 14 ejercicios con textos ES/EN/PT | Generado desde `ExerciseSeed.kt` y `ExerciseContent.kt` |
| `i18n/{es,en,pt}.json` | Textos de la interfaz | Generado desde `res/values*/strings.xml` |
| `rules/rules.json` | Umbrales y conteo de repeticiones | A mano, junto con `ExerciseRules.kt` / `RepCounter.kt` |
| `golden/` | Poses de entrada y resultado esperado | Generado desde `rules/rules.json` |

Después de cambiar ejercicios, textos o umbrales:

```bash
python3 tools/shared/export.py
./gradlew testDebugUnitTest
```

`python3 tools/shared/export.py --check` falla si lo generado quedó viejo.

Los textos conservan los marcadores de Android (`%d`, `%1$s`, `%%`). En iOS `%s` se convierte a `%@`.

Cada punto de una pose golden es `[x, y, z, visibility]`, con los 33 índices de BlazePose.
