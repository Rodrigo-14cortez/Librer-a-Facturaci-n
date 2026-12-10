package sv.edu.ues.libreria.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "proveedor", schema = "comercial")
public class Proveedor {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false)
    public UUID id;

    @Column(nullable = false, length = 200)
    public String nombre;

    @Column(length = 40)
    public String nit;

    @Column(length = 30)
    public String nrc;

    @Column(length = 35)
    public String telefono;

    @Column(length = 180)
    public String correo;

    @Column(nullable = false)
    public boolean activo = true;

    @Column(name = "creado_en", nullable = false, insertable = false, updatable = false)
    public OffsetDateTime creadoEn;
}
