# Benchmark de modelos de pose (Rápido / Equilibrado / Máximo)

Hace falta un teléfono Android real (el emulador no sirve: sin cámara y CPU x86).

1. `./gradlew assembleDebug` e instalar el APK.
2. `adb logcat -c && adb logcat -s AlignaBench:I`
3. Ajustes → *Calidad de la pose* → elegir un nivel. Entrar a una sesión con cámara y hacer ~1 min de ejercicio (persona completa en cuadro, buena luz).
4. Salir de la sesión: la app imprime una línea por modelo, p. ej.
   `model=pose_landmarker_heavy.task device=Pixel 7 n=1800 mean=21.4ms p50=20ms p95=34ms max=80ms fps=28`
5. Repetir con los tres niveles en el mismo teléfono y misma persona/ejercicio. Anotar también si apareció el aviso de respaldo automático.

Respaldo automático: si tras ~3 s de calentamiento hay 5 s seguidos con < 12 FPS, la app baja un nivel y guarda un tope (se limpia al elegir calidad a mano en Ajustes).

Precisión (no medida por la app): grabar el mismo clip y comparar ángulos/repeticiones contados contra conteo manual por modelo.
