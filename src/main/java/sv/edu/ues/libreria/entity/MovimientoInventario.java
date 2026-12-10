package sv.edu.ues.libreria.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "movimiento_inventario", schema = "comercial")
public class MovimientoInventario {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false)
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    public Producto producto;

    @Column(nullable = false, length = 30)
    public String tipo;

    @Column(nullable = false, precision = 14, scale = 3)
    public BigDecimal cantidad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venta_detalle_id", insertable = false, updatable = false)
    public VentaDetalle ventaDetalle;

    @Column(name = "venta_detalle_id")
    private UUID ventaDetalleId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compra_detalle_id", insertable = false, updatable = false)
    public CompraDetalle compraDetalle;

    @Column(name = "compra_detalle_id")
    private UUID compraDetalleId;

    @Column(name = "origen_clave", nullable = false, unique = true, length = 160)
    public String origenClave;

    @Column(columnDefinition = "text")
    public String motivo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", insertable = false, updatable = false)
    public Usuario usuario;

    @Column(name = "usuario_id")
    private UUID usuarioId;

    @Column(name = "creado_en", nullable = false, insertable = false, updatable = false)
    public OffsetDateTime creadoEn;
    public void asignarCompraDetalle(CompraDetalle valor) {
        compraDetalle = valor;
        compraDetalleId = valor == null ? null : valor.id;
    }
    public void asignarVentaDetalle(VentaDetalle valor) {
        ventaDetalle = valor;
        ventaDetalleId = valor == null ? null : valor.id;
    }
    public void asignarUsuario(Usuario valor) {
        usuario = valor;
        usuarioId = valor == null ? null : valor.id;
    }

    public Producto getProducto() {
        return producto;
    }

    public Usuario getUsuario() {
        return usuario;
    }
}
