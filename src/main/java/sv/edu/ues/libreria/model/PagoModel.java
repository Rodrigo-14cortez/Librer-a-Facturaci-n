package sv.edu.ues.libreria.model;

import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import sv.edu.ues.libreria.control.PagoService;
import sv.edu.ues.libreria.control.VentaService;
import sv.edu.ues.libreria.control.Parametros;
import sv.edu.ues.libreria.rest.*;

@Named
@ViewScoped
public class PagoModel extends AccionModel<PagoResponse> {
    @EJB
    PagoService service;
    @EJB
    VentaService ventas;

    private List<OperacionResumen> ventasRecientes = List.of();
    private OperacionResumen ventaConsultada;

    private String venta;
    private UUID ventaId;
    private UUID clave;
    private PagoRequest.Metodo metodo;
    private BigDecimal monto;
    private String referencia;
    private EstadoPagos saldo;

    public void inicializar() {
        ejecutar(() -> ventasRecientes = ventas.listar(null, "CONFIRMADA", null, null, 0, 20).elementos(), null);
        if (limpiar(venta) != null) {
            consultar();
        }
    }

    public List<OperacionResumen> getOpcionesVenta() {
        if (ventaConsultada == null || ventasRecientes.stream().anyMatch(v -> v.id().equals(ventaId))) {
            return ventasRecientes;
        }
        var opciones = new java.util.ArrayList<>(ventasRecientes);
        opciones.addFirst(ventaConsultada);
        return opciones;
    }

    public OperacionResumen getVentaConsultada() {
        return ventaConsultada;
    }

    public void consultar() {
        ventaId = null;
        saldo = null;
        ventaConsultada = null;
        if (limpiar(venta) == null) {
            buscar();
            return;
        }
        ejecutar(() -> {
            UUID consultada = Parametros.uuid(venta);
            EstadoPagos resultado = service.consultar(consultada, 0, 1);
            ventaConsultada = ventas.consultar(consultada);
            ventaId = consultada;
            saldo = resultado;
            buscar();
        }, null);
    }

    public void nuevo() {
        clave = UUID.randomUUID();
        metodo = null;
        monto = null;
        referencia = null;
    }

    public void registrar() {
        ejecutar(() -> {
            if (ventaId == null || clave == null) {
                throw new ApiException(400, "Seleccione una venta antes de registrar el pago");
            }
            service.registrar(ventaId, new PagoRequest(clave, metodo, monto, referencia));
            saldo = service.consultar(ventaId, 0, 1);
            clave = null;
            actualizarListado();
            org.primefaces.PrimeFaces.current().ajax().update("consulta:acciones");
        }, "Pago registrado.");
    }

    @Override
    protected long contar() {
        return ventaId == null ? 0 : service.consultar(ventaId, 0, 1).pagos().total();
    }

    @Override
    protected List<PagoResponse> obtenerPagina(int pagina, int tamano) {
        return ventaId == null ? List.of() : service.consultar(ventaId, pagina, tamano).pagos().elementos();
    }

    public EstadoPagos getSaldo() {
        return saldo;
    }

    public PagoRequest.Metodo[] getMetodos() {
        return PagoRequest.Metodo.values();
    }

    public String getVenta() {
        return venta;
    }

    public void setVenta(String valor) {
        venta = valor;
    }

    public PagoRequest.Metodo getMetodo() {
        return metodo;
    }

    public void setMetodo(PagoRequest.Metodo valor) {
        metodo = valor;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal valor) {
        monto = valor;
    }

    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(String valor) {
        referencia = valor;
    }

}
