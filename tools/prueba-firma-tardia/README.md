# Prueba: firma posterior a dFecFirma (fase 0 FE)

Herramienta de una sola vez, **no se usa en producción**. Manda a **SIFEN TEST** una factura de
prueba de Bodega con `dFeEmiDE` = `dFecFirma` = ahora − `HORAS`, firmada en el momento. Confirma
que SIFEN la aprueba (modo sin conexión de Gourmet: la caja arma el DE y efact lo firma después).

El certificado no sale de la máquina donde se corre: se pasa por ruta.

```bash
cd tools/prueba-firma-tardia
export PFX=/ruta/al/certificado-bodega.pfx PFX_PASS='...'
export TIMBRADO=... TIMB_INICIO=AAAA-MM-DD EST=001 PUN=00X NUM=<número sin usar en TEST>
export HORAS=3            # opcional
# export ID_CSC=... CSC=...  # opcional: el CSC de test de Bodega, si el genérico no sirve
mvn -q compile exec:java
```

Resultado esperado: `dCodRes` 0260 (aprobado) o 1005 (aprobado con observación por
extemporaneidad, si `HORAS` > 72). Si sale 1004 (firma adelantada) o un rechazo, pegar la salida
completa en el chat de CEO FRC Gourmet.
