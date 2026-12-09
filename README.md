# Mis cuentas

Apunta gastos e ingresos en segundos, también por voz. Gastos fijos, huchas de ahorro y saldo total.

## Instalar
- **App Android (apunta sola los pagos de Google Wallet):** descarga `MisCuentas.apk` de la última [Release](../../releases/latest) e instálalo.
- **Versión web:** https://jd8704.github.io/mis-cuentas/ → en Chrome, menú ⋮ → *Instalar app*.

Los datos se guardan solo en el móvil. Usa **Copia de seguridad** de vez en cuando.

## Cómo se compila
Cada cambio en `main` lanza GitHub Actions: copia `index.html` dentro de la app Android, compila y firma el APK, lo publica en Releases y actualiza la web (rama `gh-pages`).

Para que cada versión se pueda instalar encima de la anterior, la firma se lee de dos *secrets* del repositorio: `SIGNING_KEY` (keystore en base64) y `SIGNING_PASS`. Sin ellos se usa una firma temporal distinta en cada compilación.
