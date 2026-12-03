package frc.prueba;

import com.roshka.sifen.Sifen;
import com.roshka.sifen.core.SifenConfig;
import com.roshka.sifen.core.beans.DocumentoElectronico;
import com.roshka.sifen.core.beans.response.RespuestaConsultaDE;
import com.roshka.sifen.core.beans.response.RespuestaRecepcionDE;
import com.roshka.sifen.core.fields.request.de.*;
import com.roshka.sifen.core.types.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Fase 0 de la facturación electrónica (PLAN-facturacion-electronica-efact.md, FASE0 §2).
 *
 * Arma una factura de prueba de Bodega con dFeEmiDE = dFecFirma = ahora - HORAS, la firma
 * AHORA con el certificado y la manda a SIFEN TEST (ambiente DEV de jsifenlib). Sirve para
 * confirmar que SIFEN aprueba un DE firmado después de la hora declarada en dFecFirma, que es
 * lo que hace el modo sin conexión de Gourmet (arma el DE en la caja, efact firma después).
 *
 * Nunca usa el ambiente de producción. Variables de entorno:
 *   PFX, PFX_PASS        certificado de Bodega (obligatorias)
 *   TIMBRADO, TIMB_INICIO (AAAA-MM-DD), EST, PUN, NUM   timbrado de TEST y número sin usar (obligatorias)
 *   HORAS                atraso de dFecFirma (por defecto 3)
 *   ID_CSC, CSC          CSC de test (por defecto, el genérico de desarrollo de la SET)
 */
public class PruebaFirmaTardia {

    public static void main(String[] args) throws Exception {
        String pfx = req("PFX");
        String pfxPass = req("PFX_PASS");
        int horas = Integer.parseInt(env("HORAS", "3"));

        SifenConfig config = new SifenConfig(
                SifenConfig.TipoAmbiente.DEV,
                env("ID_CSC", "0001"),
                env("CSC", "ABCD0000000000000000000000000000"),
                SifenConfig.TipoCertificadoCliente.PFX,
                pfx,
                pfxPass);
        Sifen.setSifenConfig(config);

        LocalDateTime declarada = LocalDateTime.now().withNano(0).minusHours(horas);

        DocumentoElectronico de = new DocumentoElectronico();
        de.setdFecFirma(declarada);
        de.setdSisFact((short) 1);

        TgOpeDE gOpeDE = new TgOpeDE();
        gOpeDE.setiTipEmi(TTipEmi.NORMAL);
        de.setgOpeDE(gOpeDE);

        TgTimb gTimb = new TgTimb();
        gTimb.setiTiDE(TTiDE.FACTURA_ELECTRONICA);
        gTimb.setdNumTim(Integer.parseInt(req("TIMBRADO")));
        gTimb.setdEst(req("EST"));
        gTimb.setdPunExp(req("PUN"));
        gTimb.setdNumDoc(String.format("%07d", Integer.parseInt(req("NUM"))));
        gTimb.setdFeIniT(LocalDate.parse(req("TIMB_INICIO")));
        de.setgTimb(gTimb);

        TdDatGralOpe gral = new TdDatGralOpe();
        gral.setdFeEmiDE(declarada);

        TgOpeCom gOpeCom = new TgOpeCom();
        gOpeCom.setiTipTra(TTipTra.VENTA_MERCADERIA);
        gOpeCom.setiTImp(TTImp.IVA);
        gOpeCom.setcMoneOpe(CMondT.PYG);
        gral.setgOpeCom(gOpeCom);

        // Emisor: Bodega (Franco Arévalos S.A.), igual que docs/sifen/ejemplo_de_aprobado.xml.
        // En TEST la SET exige este nombre de emisor.
        TgEmis gEmis = new TgEmis();
        gEmis.setdRucEm(env("RUC", "80099482"));
        gEmis.setdDVEmi(env("DV", "5"));
        gEmis.setiTipCont(TiTipCont.PERSONA_JURIDICA);
        gEmis.setdNomEmi("DE generado en ambiente de prueba - sin valor comercial ni fiscal");
        gEmis.setdDirEmi("Av Paraguay casi 30 de Julio");
        gEmis.setdNumCas("0");
        gEmis.setcDepEmi(TDepartamento.getByVal((short) 18));
        gEmis.setcCiuEmi(4738);
        gEmis.setdDesCiuEmi("SALTO DEL GUAIRA");
        gEmis.setdTelEmi("0986128000");
        gEmis.setdEmailE("francoarevalos05@gmail.com");
        List<TgActEco> actividades = new ArrayList<>();
        TgActEco act = new TgActEco();
        act.setcActEco("46304");
        act.setdDesActEco("COMERCIO AL POR MAYOR DE BEBIDAS");
        actividades.add(act);
        gEmis.setgActEcoList(actividades);
        gral.setgEmis(gEmis);

        TgDatRec gDatRec = new TgDatRec();
        gDatRec.setiNatRec(TiNatRec.NO_CONTRIBUYENTE);
        gDatRec.setiTiOpe(TiTiOpe.B2C);
        gDatRec.setcPaisRec(PaisType.PRY);
        gDatRec.setiTipIDRec(TiTipDocRec.INNOMINADO);
        gDatRec.setdNumIDRec("0");
        gDatRec.setdNomRec("Sin Nombre");
        gral.setgDatRec(gDatRec);
        de.setgDatGralOpe(gral);

        TgDtipDE gDtipDE = new TgDtipDE();
        TgCamFE gCamFE = new TgCamFE();
        gCamFE.setiIndPres(TiIndPres.OPERACION_PRESENCIAL);
        gDtipDE.setgCamFE(gCamFE);

        TgCamCond gCamCond = new TgCamCond();
        gCamCond.setiCondOpe(TiCondOpe.CREDITO);
        TgPagCred gPagCred = new TgPagCred();
        gPagCred.setiCondCred(TiCondCred.PLAZO);
        gPagCred.setdPlazoCre("30 días");
        gCamCond.setgPagCred(gPagCred);
        gDtipDE.setgCamCond(gCamCond);

        List<TgCamItem> items = new ArrayList<>();
        TgCamItem item = new TgCamItem();
        item.setdCodInt("PRUEBA-01");
        item.setdDesProSer("Item de prueba - firma posterior a dFecFirma");
        item.setcUniMed(TcUniMed.UNI);
        item.setdCantProSer(BigDecimal.ONE);
        TgValorItem valor = new TgValorItem();
        valor.setdPUniProSer(BigDecimal.valueOf(11000));
        valor.setgValorRestaItem(new TgValorRestaItem());
        item.setgValorItem(valor);
        TgCamIVA iva = new TgCamIVA();
        iva.setiAfecIVA(TiAfecIVA.GRAVADO);
        iva.setdPropIVA(BigDecimal.valueOf(100));
        iva.setdTasaIVA(BigDecimal.valueOf(10));
        item.setgCamIVA(iva);
        items.add(item);
        gDtipDE.setgCamItemList(items);
        de.setgDtipDE(gDtipDE);
        de.setgTotSub(new TgTotSub());

        String cdc = de.obtenerCDC();
        System.out.println("== dFecFirma declarada: " + declarada + " (hace " + horas + " h); firmado ahora: " + LocalDateTime.now().withNano(0));
        System.out.println("== CDC: " + cdc);

        RespuestaRecepcionDE recepcion = Sifen.recepcionDE(de);
        System.out.println("== Respuesta recepcionDE (sincrónica):");
        System.out.println(recepcion);
        System.out.println(recepcion.getRespuestaBruta());

        RespuestaConsultaDE consulta = Sifen.consultaDE(cdc);
        System.out.println("== Respuesta consultaDE:");
        System.out.println(consulta);
        System.out.println(consulta.getRespuestaBruta());
    }

    private static String env(String nombre, String porDefecto) {
        String v = System.getenv(nombre);
        return v == null || v.isBlank() ? porDefecto : v.trim();
    }

    private static String req(String nombre) {
        String v = System.getenv(nombre);
        if (v == null || v.isBlank()) {
            throw new IllegalArgumentException("Falta la variable de entorno " + nombre);
        }
        return v.trim();
    }
}
