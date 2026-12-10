package sv.edu.ues.libreria.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "venta", schema = "comercial")
public class Venta {
    @Id
    @Column(nullable = false)
    public UUID id;

    @Column(name = "numero_interno", nullable = false, unique = true, insertable = false, updatable = false)
    public Long numeroInterno;

    @Column(nullable = false, insertable = false, updatable = false)
    public OffsetDateTime fecha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", insertable = false, updatable = false)
    public Cliente cliente;

    @Column(name = "cliente_id")
    private UUID clienteId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    public Usuario usuario;

    @Column(nullable = false, length = 20)
    public String estado = "BORRADOR";

    @Column(nullable = false, precision = 14, scale = 2)
    public BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "descuento_total", nullable = false, precision = 14, scale = 2)
    public BigDecimal descuentoTotal = BigDecimal.ZERO;

    @Column(name = "impuesto_total", nullable = false, precision = 14, scale = 2)
    public BigDecimal impuestoTotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    public BigDecimal total = BigDecimal.ZERO;

    @Column(columnDefinition = "text")
    public String observaciones;

    @Column(name = "confirmada_en")
    public OffsetDateTime confirmadaEn;

    @Column(name = "creada_en", nullable = false, insertable = false, updatable = false)
    public OffsetDateTime creadaEn;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.PERSIST)
    public List<VentaDetalle> detalles = new ArrayList<>();

    @OneToMany(mappedBy = "venta")
    public List<Pago> pagos = new ArrayList<>();
    public void asignarCliente(Cliente valor) {
        cliente = valor;
        clienteId = valor == null ? null : valor.id;
    }

    public Cliente getCliente() {
        return cliente;
    }
    public Usuario getUsuario() {
        return usuario;
    }
}
