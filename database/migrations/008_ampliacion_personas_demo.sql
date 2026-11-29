-- Corrige las tres fotos originales y agrega nueve personas academicas.
-- Todos los cambios son idempotentes y se identifican por documento.
UPDATE personas SET foto_url = 'https://randomuser.me/api/portraits/women/2.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '10000001'
  AND (foto_url IS NULL OR TRIM(foto_url) = '');

UPDATE personas SET foto_url = 'https://randomuser.me/api/portraits/men/2.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '10000002'
  AND (foto_url IS NULL OR TRIM(foto_url) = '');

UPDATE personas SET foto_url = 'https://randomuser.me/api/portraits/women/3.jpg'
WHERE tipo_documento = 'CE' AND numero_documento = '20000001'
  AND (foto_url IS NULL OR TRIM(foto_url) = '');

INSERT INTO personas (empresa_id, estado_acceso_id, tipo_documento, numero_documento,
        nombres, apellidos, telefono, correo, tipo_persona, activa, foto_url)
SELECT 2, 5, 'CC', '11000001', 'Valentina', 'Rojas Demo', '3101000001',
       'valentina.rojas.demo@example.com', 'TRABAJADOR', TRUE,
       'https://randomuser.me/api/portraits/women/4.jpg'
WHERE NOT EXISTS (SELECT 1 FROM personas WHERE tipo_documento = 'CC' AND numero_documento = '11000001');

INSERT INTO personas (empresa_id, estado_acceso_id, tipo_documento, numero_documento,
        nombres, apellidos, telefono, correo, tipo_persona, activa, foto_url)
SELECT 1, 5, 'CC', '11000002', 'Mateo', 'Cardenas Demo', '3101000002',
       'mateo.cardenas.demo@example.com', 'TRABAJADOR', TRUE,
       'https://randomuser.me/api/portraits/men/3.jpg'
WHERE NOT EXISTS (SELECT 1 FROM personas WHERE tipo_documento = 'CC' AND numero_documento = '11000002');

INSERT INTO personas (empresa_id, estado_acceso_id, tipo_documento, numero_documento,
        nombres, apellidos, telefono, correo, tipo_persona, activa, foto_url)
SELECT 1, 5, 'CE', '21000001', 'Laura', 'Mendoza Demo', '3102000001',
       'laura.mendoza.demo@example.com', 'VISITANTE', TRUE,
       'https://randomuser.me/api/portraits/women/5.jpg'
WHERE NOT EXISTS (SELECT 1 FROM personas WHERE tipo_documento = 'CE' AND numero_documento = '21000001');

INSERT INTO personas (empresa_id, estado_acceso_id, tipo_documento, numero_documento,
        nombres, apellidos, telefono, correo, tipo_persona, activa, foto_url)
SELECT 2, 5, 'CE', '21000002', 'Nicolas', 'Torres Demo', '3102000002',
       'nicolas.torres.demo@example.com', 'VISITANTE', TRUE,
       'https://randomuser.me/api/portraits/men/4.jpg'
WHERE NOT EXISTS (SELECT 1 FROM personas WHERE tipo_documento = 'CE' AND numero_documento = '21000002');

INSERT INTO personas (empresa_id, estado_acceso_id, tipo_documento, numero_documento,
        nombres, apellidos, telefono, correo, tipo_persona, activa, foto_url)
SELECT 2, 5, 'CC', '11000003', 'Camila', 'Herrera Demo', '3101000003',
       'camila.herrera.demo@example.com', 'TRABAJADOR', TRUE,
       'https://randomuser.me/api/portraits/women/6.jpg'
WHERE NOT EXISTS (SELECT 1 FROM personas WHERE tipo_documento = 'CC' AND numero_documento = '11000003');

INSERT INTO personas (empresa_id, estado_acceso_id, tipo_documento, numero_documento,
        nombres, apellidos, telefono, correo, tipo_persona, activa, foto_url)
SELECT 1, 5, 'CC', '11000004', 'Diego', 'Ramirez Demo', '3101000004',
       'diego.ramirez.demo@example.com', 'TRABAJADOR', TRUE,
       'https://randomuser.me/api/portraits/men/5.jpg'
WHERE NOT EXISTS (SELECT 1 FROM personas WHERE tipo_documento = 'CC' AND numero_documento = '11000004');

INSERT INTO personas (empresa_id, estado_acceso_id, tipo_documento, numero_documento,
        nombres, apellidos, telefono, correo, tipo_persona, activa, foto_url)
SELECT 1, 5, 'CE', '21000003', 'Mariana', 'Lopez Demo', '3102000003',
       'mariana.lopez.demo@example.com', 'VISITANTE', TRUE,
       'https://randomuser.me/api/portraits/women/7.jpg'
WHERE NOT EXISTS (SELECT 1 FROM personas WHERE tipo_documento = 'CE' AND numero_documento = '21000003');

INSERT INTO personas (empresa_id, estado_acceso_id, tipo_documento, numero_documento,
        nombres, apellidos, telefono, correo, tipo_persona, activa, foto_url)
SELECT 2, 5, 'CE', '21000004', 'Andres', 'Vargas Demo', '3102000004',
       'andres.vargas.demo@example.com', 'VISITANTE', TRUE,
       'https://randomuser.me/api/portraits/men/6.jpg'
WHERE NOT EXISTS (SELECT 1 FROM personas WHERE tipo_documento = 'CE' AND numero_documento = '21000004');

INSERT INTO personas (empresa_id, estado_acceso_id, tipo_documento, numero_documento,
        nombres, apellidos, telefono, correo, tipo_persona, activa, foto_url)
SELECT 2, 5, 'CC', '11000005', 'Sofia', 'Castillo Demo', '3101000005',
       'sofia.castillo.demo@example.com', 'TRABAJADOR', TRUE,
       'https://randomuser.me/api/portraits/women/10.jpg'
WHERE NOT EXISTS (SELECT 1 FROM personas WHERE tipo_documento = 'CC' AND numero_documento = '11000005');
