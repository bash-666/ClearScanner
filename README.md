# ClearScanner

Escáner de documentos para Android, libre de anuncios.

## v1.9.0
- Crear firma: los trazos ya se ven en vivo (antes solo al salir); dibujo por trazos con estado
- Etiqueta: dibujo por trazos, sin crash al dibujar sobre la imagen (ya no se muta el bitmap durante el dibujo)
- Marca de agua: la vista previa del PDF ahora renderiza el PDF real, así la marca de agua aplicada sí se ve
- Configuración: tema (Claro/Oscuro/Sistema), color de acento, motor de cámara (CameraX/Camera1), sonido del obturador, calidad de imagen, nombre del documento (+Fecha/+Hora), tamaño de página, resolución (150/300 DPI), orientación, escala, correo por defecto, idioma OCR
- Menú lateral: Configuración, Sincronización con la nube, Copia de seguridad, Papelera, Tutorial, Versión Pro, Contacto, Acerca de
- Copia de seguridad: crear ZIP de todos los documentos y restaurar desde ZIP
- Papelera: eliminar mueve a la papelera, con restaurar y eliminar para siempre
- Tutorial: guía completa de uso
- Ordenar documentos por: fecha de creación/modificación asc/desc, nombre asc/desc
- v1.8.0: B/N gris suave, brillo/contraste/saturación arreglados, marca de agua en vivo, crear firma
- v1.7.0: vista previa del PDF interna con tamaño, marca de agua y ajustes
- v1.6.0: iconos menús, auto-borde con lupa y sin trabas, filtros referencia, B/N reversible
- v1.5.0: cámara sin título, nivel toggle, detalle documento, visor y etiqueta
- v1.4.0: 2 pantallas tras captura fusionadas
- v1.2.0: cámara estilo referencia y menú de documento completo
- v1.1.0: Mis documentos, importar PDF/imágenes, filtros, recorte OpenCV, OCR ML Kit

## Compilar
GitHub Actions compila el APK release. Workflow en `.github/workflows/build.yml`.

## Licencia
GPL-3.0
