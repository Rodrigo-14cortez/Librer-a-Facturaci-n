-- LIBRERIA | MODELO DE DATOS INICIAL V0.1 | PostgreSQL 18
-- Proyecto academico. Dos modulos: comercial (operativo) y fiscal (estructura preparatoria).
-- No contiene credenciales, datos reales ni implementacion de facturacion autorizada.
-- Todas las decisiones contables y fiscales quedan sujetas a validacion.

BEGIN;

CREATE SCHEMA IF NOT EXISTS comercial;
CREATE SCHEMA IF NOT EXISTS fiscal;

-- =============================================================
-- MODULO 1: COMERCIAL (primero en desarrollarse)
-- =============================================================

CREATE TABLE IF NOT EXISTS comercial.usuario (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre VARCHAR(120) NOT NULL CHECK (length(btrim(nombre)) > 0),
    correo VARCHAR(180) NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    rol VARCHAR(20) NOT NULL DEFAULT 'CAJA'
        CHECK (rol IN ('ADMIN', 'CAJA')),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);
COMMENT ON TABLE comercial.usuario IS 'Usuarios internos; password_hash se genera en el backend (Argon2id o bcrypt).';

CREATE TABLE IF NOT EXISTS comercial.categoria (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre VARCHAR(100) NOT NULL UNIQUE CHECK (length(btrim(nombre)) > 0),
    descripcion TEXT,
    activa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS comercial.producto (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    categoria_id UUID REFERENCES comercial.categoria(id),
    sku VARCHAR(60) UNIQUE,
    codigo_barras VARCHAR(80) UNIQUE,
    nombre VARCHAR(180) NOT NULL CHECK (length(btrim(nombre)) > 0),
    descripcion TEXT,
    unidad_medida VARCHAR(20) NOT NULL DEFAULT 'UNIDAD',
    precio_venta NUMERIC(14,4) NOT NULL CHECK (precio_venta >= 0),
    precio_costo_referencia NUMERIC(14,4) CHECK (precio_costo_referencia >= 0),
    controla_existencias BOOLEAN NOT NULL DEFAULT TRUE,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (sku IS NULL OR length(btrim(sku)) > 0),
    CHECK (codigo_barras IS NULL OR length(btrim(codigo_barras)) > 0)
);
COMMENT ON TABLE comercial.producto IS 'El codigo de barras es opcional: hay articulos sin codigo en la libreria.';

CREATE TABLE IF NOT EXISTS comercial.cliente (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre_razon_social VARCHAR(200) NOT NULL CHECK (length(btrim(nombre_razon_social)) > 0),
    tipo_identificacion VARCHAR(30),
    numero_identificacion VARCHAR(40),
    nrc VARCHAR(30),
    correo VARCHAR(180),
    telefono VARCHAR(35),
    direccion TEXT,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tipo_identificacion, numero_identificacion)
);
COMMENT ON TABLE comercial.cliente IS 'Una venta puede usar cliente_id NULL para consumidor no individualizado cuando sea legalmente permitido.';

CREATE TABLE IF NOT EXISTS comercial.proveedor (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre VARCHAR(200) NOT NULL CHECK (length(btrim(nombre)) > 0),
    nit VARCHAR(40),
    nrc VARCHAR(30),
    telefono VARCHAR(35),
    correo VARCHAR(180),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS comercial.venta (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    numero_interno BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
    fecha TIMESTAMPTZ NOT NULL DEFAULT now(),
    cliente_id UUID REFERENCES comercial.cliente(id),
    usuario_id UUID NOT NULL REFERENCES comercial.usuario(id),
    estado VARCHAR(20) NOT NULL DEFAULT 'BORRADOR'
        CHECK (estado IN ('BORRADOR', 'CONFIRMADA', 'ANULADA')),
    subtotal NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
    descuento_total NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (descuento_total >= 0),
    impuesto_total NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (impuesto_total >= 0),
    total NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (total >= 0),
    observaciones TEXT,
    confirmada_en TIMESTAMPTZ,
    creada_en TIMESTAMPTZ NOT NULL DEFAULT now()
);
COMMENT ON TABLE comercial.venta IS 'Estado comercial NO equivale al estado fiscal de su DTE.';
COMMENT ON COLUMN comercial.venta.impuesto_total IS 'Monto determinado por reglas tributarias aprobadas; no calcular con porcentaje fijo en BD.';

CREATE TABLE IF NOT EXISTS comercial.venta_detalle (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    venta_id UUID NOT NULL REFERENCES comercial.venta(id),
    producto_id UUID NOT NULL REFERENCES comercial.producto(id),
    nombre_producto VARCHAR(180) NOT NULL,
    cantidad NUMERIC(14,3) NOT NULL CHECK (cantidad > 0),
    precio_unitario NUMERIC(14,4) NOT NULL CHECK (precio_unitario >= 0),
    descuento_monto NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (descuento_monto >= 0),
    total_linea NUMERIC(14,2) GENERATED ALWAYS AS
        (round(cantidad * precio_unitario - descuento_monto, 2)) STORED,
    CHECK (descuento_monto <= cantidad * precio_unitario)
);
COMMENT ON TABLE comercial.venta_detalle IS 'Nombre y precio se congelan para preservar historial ante cambios del catalogo.';

CREATE TABLE IF NOT EXISTS comercial.pago (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    venta_id UUID NOT NULL REFERENCES comercial.venta(id),
    metodo VARCHAR(25) NOT NULL
        CHECK (metodo IN ('EFECTIVO', 'TARJETA', 'TRANSFERENCIA', 'OTRO')),
    monto NUMERIC(14,2) NOT NULL CHECK (monto > 0),
    referencia VARCHAR(120),
    fecha TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS comercial.compra (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    numero_interno BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
    proveedor_id UUID REFERENCES comercial.proveedor(id),
    usuario_id UUID NOT NULL REFERENCES comercial.usuario(id),
    fecha TIMESTAMPTZ NOT NULL DEFAULT now(),
    referencia_documento VARCHAR(120),
    estado VARCHAR(20) NOT NULL DEFAULT 'BORRADOR'
        CHECK (estado IN ('BORRADOR', 'RECIBIDA', 'ANULADA')),
    total NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (total >= 0),
    observaciones TEXT
);

CREATE TABLE IF NOT EXISTS comercial.compra_detalle (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    compra_id UUID NOT NULL REFERENCES comercial.compra(id),
    producto_id UUID NOT NULL REFERENCES comercial.producto(id),
    cantidad NUMERIC(14,3) NOT NULL CHECK (cantidad > 0),
    costo_unitario NUMERIC(14,4) NOT NULL CHECK (costo_unitario >= 0),
    total_linea NUMERIC(14,2) GENERATED ALWAYS AS
        (round(cantidad * costo_unitario, 2)) STORED
);

-- Inventario: libro de movimientos (no duplicar existencia en producto).
-- cantidad positiva = entrada; negativa = salida.
CREATE TABLE IF NOT EXISTS comercial.movimiento_inventario (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    producto_id UUID NOT NULL REFERENCES comercial.producto(id),
    tipo VARCHAR(30) NOT NULL CHECK (tipo IN (
        'INICIAL', 'COMPRA', 'VENTA', 'DEVOLUCION_CLIENTE',
        'DEVOLUCION_PROVEEDOR', 'AJUSTE'
    )),
    cantidad NUMERIC(14,3) NOT NULL CHECK (cantidad <> 0),
    venta_detalle_id UUID REFERENCES comercial.venta_detalle(id),
    compra_detalle_id UUID REFERENCES comercial.compra_detalle(id),
    origen_clave VARCHAR(160) NOT NULL UNIQUE,
    motivo TEXT,
    usuario_id UUID REFERENCES comercial.usuario(id),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (NOT (venta_detalle_id IS NOT NULL AND compra_detalle_id IS NOT NULL)),
    CHECK (
        (tipo IN ('INICIAL', 'COMPRA', 'DEVOLUCION_CLIENTE') AND cantidad > 0)
        OR (tipo IN ('VENTA', 'DEVOLUCION_PROVEEDOR') AND cantidad < 0)
        OR (tipo = 'AJUSTE')
    )
);
COMMENT ON TABLE comercial.movimiento_inventario IS 'Movimientos inmutables por convencion. origen_clave evita repetir una salida o entrada en reintentos.';

CREATE OR REPLACE VIEW comercial.v_existencias AS
SELECT p.id AS producto_id, p.sku, p.nombre, p.controla_existencias,
       COALESCE(SUM(m.cantidad), 0)::NUMERIC(18,3) AS existencia
FROM comercial.producto p
LEFT JOIN comercial.movimiento_inventario m ON m.producto_id = p.id
GROUP BY p.id, p.sku, p.nombre, p.controla_existencias;

-- =============================================================
-- MODULO 2: FISCAL (preparatorio, pendiente de validacion normativa)
-- =============================================================

CREATE TABLE IF NOT EXISTS fiscal.emisor (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre_razon_social VARCHAR(200) NOT NULL,
    nit VARCHAR(30) NOT NULL UNIQUE,
    nrc VARCHAR(30),
    codigo_actividad VARCHAR(20),
    descripcion_actividad VARCHAR(200),
    correo VARCHAR(180),
    telefono VARCHAR(35),
    direccion JSONB,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);
COMMENT ON TABLE fiscal.emisor IS 'Solo datos generales del contribuyente; NUNCA almacenar claves privadas aqui.';

CREATE TABLE IF NOT EXISTS fiscal.dte (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    emisor_id UUID NOT NULL REFERENCES fiscal.emisor(id),
    venta_id UUID REFERENCES comercial.venta(id),
    compra_id UUID REFERENCES comercial.compra(id),
    tipo_dte VARCHAR(2) NOT NULL CHECK (tipo_dte ~ '^[0-9]{2}$'),
    ambiente VARCHAR(12) NOT NULL DEFAULT 'PRUEBAS'
        CHECK (ambiente IN ('PRUEBAS', 'PRODUCCION')),
    version_esquema INTEGER CHECK (version_esquema > 0),
    codigo_generacion UUID,
    numero_control VARCHAR(80),
    sello_recepcion VARCHAR(150),
    fecha_emision TIMESTAMPTZ,
    estado_interno VARCHAR(20) NOT NULL DEFAULT 'BORRADOR'
        CHECK (estado_interno IN (
            'BORRADOR', 'GENERADO', 'FIRMADO', 'ENVIADO',
            'ACEPTADO', 'RECHAZADO', 'INVALIDADO', 'PENDIENTE'
        )),
    json_dte JSONB,
    documento_firmado TEXT,
    respuesta_recepcion JSONB,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (ambiente, codigo_generacion),
    UNIQUE (emisor_id, ambiente, numero_control),
    CHECK (NOT (venta_id IS NOT NULL AND compra_id IS NOT NULL))
);
COMMENT ON TABLE fiscal.dte IS 'Esqueleto preliminar: NO es el JSON Schema oficial ni habilita emision real.';
COMMENT ON COLUMN fiscal.dte.estado_interno IS 'Estados internos de la aplicacion, NO codigos de estado oficiales de Hacienda.';

CREATE TABLE IF NOT EXISTS fiscal.dte_evento (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dte_id UUID NOT NULL REFERENCES fiscal.dte(id),
    tipo_evento VARCHAR(40) NOT NULL
        CHECK (tipo_evento IN ('INVALIDACION', 'CONTINGENCIA', 'RETORNO', 'OTRO')),
    estado_interno VARCHAR(20) NOT NULL DEFAULT 'BORRADOR'
        CHECK (estado_interno IN ('BORRADOR', 'ENVIADO', 'ACEPTADO', 'RECHAZADO')),
    json_evento JSONB,
    sello_recepcion VARCHAR(150),
    fecha_evento TIMESTAMPTZ NOT NULL DEFAULT now(),
    respuesta JSONB
);

CREATE TABLE IF NOT EXISTS fiscal.intento_transmision (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dte_id UUID REFERENCES fiscal.dte(id),
    evento_id UUID REFERENCES fiscal.dte_evento(id),
    fecha TIMESTAMPTZ NOT NULL DEFAULT now(),
    resultado VARCHAR(25) NOT NULL
        CHECK (resultado IN ('ENVIADO', 'ACEPTADO', 'RECHAZADO', 'ERROR_RED', 'ERROR_INTERNO')),
    respuesta_codigo VARCHAR(80),
    detalle_error TEXT,
    respuesta_json JSONB,
    CHECK ((dte_id IS NOT NULL) <> (evento_id IS NOT NULL))
);

-- Indices para busqueda frecuente de catalogo y consultas operativas.
CREATE INDEX IF NOT EXISTS ix_producto_nombre ON comercial.producto (lower(nombre));
CREATE INDEX IF NOT EXISTS ix_producto_categoria ON comercial.producto (categoria_id);
CREATE INDEX IF NOT EXISTS ix_venta_fecha ON comercial.venta (fecha DESC);
CREATE INDEX IF NOT EXISTS ix_venta_cliente ON comercial.venta (cliente_id);
CREATE INDEX IF NOT EXISTS ix_venta_detalle_venta ON comercial.venta_detalle (venta_id);
CREATE INDEX IF NOT EXISTS ix_pago_venta ON comercial.pago (venta_id);
CREATE INDEX IF NOT EXISTS ix_compra_fecha ON comercial.compra (fecha DESC);
CREATE INDEX IF NOT EXISTS ix_compra_detalle_compra ON comercial.compra_detalle (compra_id);
CREATE INDEX IF NOT EXISTS ix_movimiento_producto_fecha ON comercial.movimiento_inventario (producto_id, creado_en DESC);
CREATE INDEX IF NOT EXISTS ix_dte_venta ON fiscal.dte (venta_id);
CREATE INDEX IF NOT EXISTS ix_dte_estado ON fiscal.dte (estado_interno, creado_en DESC);
CREATE INDEX IF NOT EXISTS ix_dte_evento_dte ON fiscal.dte_evento (dte_id);
CREATE INDEX IF NOT EXISTS ix_intento_dte ON fiscal.intento_transmision (dte_id, fecha DESC);

COMMIT;
