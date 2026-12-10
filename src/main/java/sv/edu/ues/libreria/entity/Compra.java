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
@Table(name = "compra", schema = "comercial")
public class Compra {
    @Id
    @Column(nullable = false)
    public UUID id;

    @Column(name = "numero_interno", nullable = false, unique = true, insertable = false, updatable = false)
    public Long numeroInterno;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proveedor_id", insertable = false, updatable = false)
    public Proveedor proveedor;

    @Column(name = "proveedor_id")
    private UUID proveedorId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    public Usuario usuario;

    @Column(nullable = false, insertable = false, updatable = false)
    public OffsetDateTime fecha;

    @Column(name = "referencia_documento", length = 120)
    public String referenciaDocumento;

    @Column(nullable = false, length = 20)
    public String estado = "BORRADOR";

    @Column(nullable = false, precision = 14, scale = 2)
    public BigDecimal total = BigDecimal.ZERO;

    @Column(columnDefinition = "text")
    public String observaciones;

    @OneToMany(mappedBy = "compra", cascade = CascadeType.PERSIST)
    public List<CompraDetalle> detalles = new ArrayList<>();
    public void asignarProveedor(Proveedor valor) {
        proveedor = valor;
        proveedorId = valor == null ? null : valor.id;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }
    public Usuario getUsuario() {
        return usuario;
    }
}
