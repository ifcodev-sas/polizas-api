-- Póliza 1: Individual ACTIVA
INSERT INTO polizas (tipo, estado, tomador, asegurado, beneficiario, canon_mensual, prima, vigencia_inicio, vigencia_fin, created_at, updated_at)
VALUES ('INDIVIDUAL', 'ACTIVA', 'Carlos Rodríguez Martínez', 'Carlos Rodríguez Martínez', 'Inmuebles Rivera S.A.S.', 1800000.00, 21600000.00, '2024-01-01', '2024-12-31', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Póliza 2: Colectiva ACTIVA con 2 riesgos
INSERT INTO polizas (tipo, estado, tomador, asegurado, beneficiario, canon_mensual, prima, vigencia_inicio, vigencia_fin, created_at, updated_at)
VALUES ('COLECTIVA', 'ACTIVA', 'Inmobiliaria XYZ Ltda.', NULL, 'Arrendadores Unidos Cartagena', 2500000.00, 30000000.00, '2024-01-01', '2024-12-31', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Riesgo 1 para Póliza 2
INSERT INTO riesgos (poliza_id, nombre_arrendatario, direccion_inmueble, valor_canon_riesgo, estado, created_at, updated_at)
VALUES (2, 'María Fernanda López', 'Calle 32 # 18-45 Apto 301, Bocagrande', 1200000.00, 'ACTIVO', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Riesgo 2 para Póliza 2
INSERT INTO riesgos (poliza_id, nombre_arrendatario, direccion_inmueble, valor_canon_riesgo, estado, created_at, updated_at)
VALUES (2, 'Andres Felipe Torres', 'Carrera 4 # 7-120 Local 5, Centro Histórico', 1300000.00, 'ACTIVO', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Póliza 3: Individual CANCELADA
INSERT INTO polizas (tipo, estado, tomador, asegurado, beneficiario, canon_mensual, prima, vigencia_inicio, vigencia_fin, created_at, updated_at)
VALUES ('INDIVIDUAL', 'CANCELADA', 'Laura Patricia Gómez', 'Laura Patricia Gómez', 'Finca Raíz del Caribe S.A.', 950000.00, 5700000.00, '2023-01-01', '2023-06-30', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
