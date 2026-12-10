package sv.edu.ues.libreria.entity;

import jakarta.persistence.Column;
import jakarta.persistence.ColumnResult;
import jakarta.persistence.ConstructorResult;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.SqlResultSetMapping;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import sv.edu.ues.libreria.rest.InventarioFila;

@Entity
@Table(name = "producto", schema = "comercial")
@SqlResultSetMapping(name = "InventarioFila", classes = @ConstructorResult(
    targetClass = InventarioFila.class, columns = {
        @ColumnResult(name = "producto_id", type = UUID.class),
        @ColumnResult(name = "sku", type = String.class),
        @ColumnResult(name = "nombre", type = String.class),
        @ColumnResult(name = "controla_existencias", type = boolean.class),
        @ColumnResult(name = "existencia", type = BigDecimal.class)
    }))
public class Producto {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;
    @Column(name = "categoria_id", insertable = false, updatable = false)
    private UUID categoriaId;
    @Column(length = 60, unique = true)
    private String sku;
    @Column(name = "codigo_barras", length = 80, unique = true)
    private String codigoBarras;
    @Column(nullable = false, length = 180)
    private String nombre;
    @Column(columnDefinition = "text")
    private String descripcion;
    @Column(name = "unidad_medida", nullable = false, length = 20)
    private String unidadMedida = "UNIDAD";
    @Column(name = "precio_venta", nullable = false, precision = 14, scale = 4)
    private BigDecimal precioVenta;
    @Column(name = "precio_costo_referencia", precision = 14, scale = 4)
    private BigDecimal precioCostoReferencia;
    @Column(name = "controla_existencias", nullable = false)
    private boolean controlaExistencias = true;
    @Column(nullable = false)
    private boolean activo = true;
    @Column(name = "creado_en", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime creadoEn;
    @Column(name = "actualizado_en", nullable = false, insertable = false)
    private OffsetDateTime actualizadoEn;

    @PreUpdate
    void actualizarFecha() {
        this.actualizadoEn = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getId() {
        return id;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public UUID getCategoriaId() {
        return categoriaId;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
        this.categoriaId = categoria == null ? null : categoria.getId();
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public void setCodigoBarras(String codigoBarras) {
        this.codigoBarras = codigoBarras;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getUnidadMedida() {
        return unidadMedida;
    }

    public void setUnidadMedida(String unidadMedida) {
        this.unidadMedida = unidadMedida;
    }

    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }

    public void setPrecioVenta(BigDecimal precioVenta) {
        this.precioVenta = precioVenta;
    }

    public BigDecimal getPrecioCostoReferencia() {
        return precioCostoReferencia;
    }

    public void setPrecioCostoReferencia(BigDecimal precioCostoReferencia) {
        this.precioCostoReferencia = precioCostoReferencia;
    }

    public boolean getControlaExistencias() {
        return controlaExistencias;
    }

    public void setControlaExistencias(boolean controlaExistencias) {
        this.controlaExistencias = controlaExistencias;
    }

    public boolean getActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }

    public OffsetDateTime getActualizadoEn() {
        return actualizadoEn;
    }
}
