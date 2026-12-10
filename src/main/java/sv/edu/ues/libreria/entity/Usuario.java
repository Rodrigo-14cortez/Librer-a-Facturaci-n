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
@Table(name = "usuario", schema = "comercial")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false)
    public UUID id;

    @Column(nullable = false, length = 120)
    public String nombre;

    @Column(nullable = false, unique = true, length = 180)
    public String correo;

    @Column(name = "password_hash", nullable = false, columnDefinition = "text")
    public String passwordHash;

    @Column(nullable = false, length = 20)
    public String rol = "CAJA";

    @Column(nullable = false)
    public boolean activo = true;

    @Column(name = "creado_en", nullable = false, insertable = false, updatable = false)
    public OffsetDateTime creadoEn;
}
