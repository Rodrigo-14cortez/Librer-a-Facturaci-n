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
import java.util.UUID;

@Entity
@Table(name = "venta_detalle", schema = "comercial")
public class VentaDetalle {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false)
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    public Venta venta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    public Producto producto;

    @Column(name = "nombre_producto", nullable = false, length = 180)
    public String nombreProducto;

    @Column(nullable = false, precision = 14, scale = 3)
    public BigDecimal cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 14, scale = 4)
    public BigDecimal precioUnitario;

    @Column(name = "descuento_monto", nullable = false, precision = 14, scale = 2)
    public BigDecimal descuentoMonto = BigDecimal.ZERO;

    @Column(name = "total_linea", precision = 14, scale = 2, insertable = false, updatable = false)
    public BigDecimal totalLinea;

    public Producto getProducto() {
        return producto;
    }
}
