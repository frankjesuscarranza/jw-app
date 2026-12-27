# Instrucciones para agentes de IA

Este archivo es para ti, la IA que va a trabajar en este repositorio. Tu usuario puede
no ser programador: explica lo que haces en lenguaje llano y no des nada por sabido.

## Antes de tocar nada

1. **Ponte al día con el repositorio**: `git pull` en `main` antes de empezar cualquier
   tarea, siempre. Otros colaboradores (y sus IAs) pueden haber cambiado cosas desde
   la última vez.
2. **Crea una rama nueva** para la tarea: `git checkout -b <nombre-corto-descriptivo>`.
   Nunca trabajes directamente en `main`.

## Compilar y probar

```bash
cd android
./gradlew assembleRelease
```

- El APK sale en `android/app/build/outputs/apk/release/app-release.apk`.
- Si hay una tablet conectada por adb, instala con `adb install -r <apk>` y comprueba
  en pantalla lo que has cambiado antes de darlo por hecho. Si no la hay, dilo
  claramente: «compila, pero no lo he podido probar en pantalla».
- Tras instalar, arranque en frío: `adb shell am force-stop es.frank.jwtablet` y
  luego `adb shell am start -n es.frank.jwtablet/.MainActivity`.
- Mira si hay errores: `adb logcat -d -s AndroidRuntime:E`.

## Normas del proyecto

- **Todo en español**: código (nombres y comentarios), textos y conversación.
- **Textos de la interfaz**: siempre en `android/.../ui/Idioma.kt`, con versión en
  español y en inglés. Nada de cadenas sueltas en las pantallas.
- **Rendimiento ante todo** (es una app de tablet que debe ir fina):
  - Las animaciones continuas solo en fase de dibujo: `graphicsLayer`, `Animatable`
    leído en draw, `drawBehind`/`drawWithContent`. Nunca animar recomponiendo cada
    fotograma.
  - Recomposiciones puntuales de transición (one-shot) sí están bien.
  - Estados que cambian con el scroll se leen en draw o con `derivedStateOf`, no en
    composición directa.
- **No inventes funciones que nadie pidió.** Haz lo que pide la tarea y mejoras
  pequeñas de UX/UI relacionadas; cualquier idea mayor, proponla antes de hacerla.
- El contenido viene de jw.org: este proyecto no guarda ni redistribuye contenido en
  el repositorio, solo código.

## Al terminar

1. Revisa lo que cambiaste (`git diff`) y quita restos de pruebas.
2. Commit en tu rama con un mensaje claro de qué y por qué.
3. `git push` de la rama y abre un **pull request** describiendo: qué se cambió,
   cómo se probó (en tablet o solo compilado) y capturas si es visual.
4. **Nunca** hagas push a `main` ni fusiones tu propio pull request: lo revisa otra
   persona.

## El servidor (`servidor/`)

No forma parte del build de la app; se despliega aparte con Docker sobre un clon de
[jw-api](https://github.com/mtdvlpr-org/jw-api). Si cambias algo ahí, dilo en el pull
request para que quien tenga servidor propio sepa que debe reconstruirlo.
