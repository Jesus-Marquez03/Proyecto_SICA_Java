-- Fotografias ilustrativas para las tres personas academicas conocidas.
-- Es idempotente y no reemplaza una URL ya asignada por el usuario.
UPDATE personas SET foto_url = 'https://randomuser.me/api/portraits/women/2.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '10000001'
  AND (foto_url IS NULL OR TRIM(foto_url) = '');

UPDATE personas SET foto_url = 'https://randomuser.me/api/portraits/men/2.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '10000002'
  AND (foto_url IS NULL OR TRIM(foto_url) = '');

UPDATE personas SET foto_url = 'https://randomuser.me/api/portraits/women/3.jpg'
WHERE tipo_documento = 'CE' AND numero_documento = '20000001'
  AND (foto_url IS NULL OR TRIM(foto_url) = '');
