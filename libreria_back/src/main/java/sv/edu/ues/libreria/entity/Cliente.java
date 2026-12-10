package sv.edu.ues.libreria.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "cliente", schema = "comercial", uniqueConstraints =
    @UniqueConstraint(columnNames = {"tipo_identificacion", "numero_identificacion"}))
public class Cliente {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false)
    public UUID id;

    @Column(name = "nombre_razon_social", nullable = false, length = 200)
    public String nombreRazonSocial;

    @Column(name = "tipo_identificacion", length = 30)
    public String tipoIdentificacion;

    @Column(name = "numero_identificacion", length = 40)
    public String numeroIdentificacion;

    @Column(length = 30)
    public String nrc;

    @Column(length = 180)
    public String correo;

    @Column(length = 35)
    public String telefono;

    @Column(columnDefinition = "text")
    public String direccion;

    @Column(nullable = false)
    public boolean activo = true;

    @Column(name = "creado_en", nullable = false, insertable = false, updatable = false)
    public OffsetDateTime creadoEn;
}
