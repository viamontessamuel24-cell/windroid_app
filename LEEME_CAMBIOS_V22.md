# Windroid v22 (acumulativa: incluye v1 a v21)
ACTUALIZA ENCIMA de la v21 (versionCode 113).
- Corrige el error de compilación "Invalid unicode escape sequence" en root_guide_body: el texto de la guía de root usaba CDATA con etiquetas <br/>, que aapt2 procesaba mal. Ahora es texto plano con saltos de línea normales (\n), sin CDATA ni HTML.
