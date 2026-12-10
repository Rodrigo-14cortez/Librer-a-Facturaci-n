package sv.edu.ues.libreria.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "pago", schema = "comercial")
public class Pago {
    @Id
    @Column(nullable = false)
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    public Venta venta;

    @Column(nullable = false, length = 25)
    public String metodo;

    @Column(nullable = false, precision = 14, scale = 2)
    public BigDecimal monto;

    @Column(length = 120)
    public String referencia;

    @Column(nullable = false, insertable = false, updatable = false)
    public OffsetDateTime fecha;

    public Venta getVenta() {
        return venta;
    }
}
