-- Sustituye solamente fotos academicas conocidas o ausentes por recursos locales.
-- Una URL personalizada diferente se conserva. La migracion es idempotente.
UPDATE personas SET foto_url = 'classpath:/images/personas-demo/andrea-trabajadora.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '10000001'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/women/2.jpg',
                       'classpath:/images/personas-demo/andrea-trabajadora.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/bruno-restringido.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '10000002'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/men/2.jpg',
                       'classpath:/images/personas-demo/bruno-restringido.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/carla-invitada.jpg'
WHERE tipo_documento = 'CE' AND numero_documento = '20000001'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/women/3.jpg',
                       'classpath:/images/personas-demo/carla-invitada.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/valentina-rojas.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '11000001'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/women/4.jpg',
                       'classpath:/images/personas-demo/valentina-rojas.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/mateo-cardenas.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '11000002'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/men/3.jpg',
                       'classpath:/images/personas-demo/mateo-cardenas.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/laura-mendoza.jpg'
WHERE tipo_documento = 'CE' AND numero_documento = '21000001'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/women/5.jpg',
                       'classpath:/images/personas-demo/laura-mendoza.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/nicolas-torres.jpg'
WHERE tipo_documento = 'CE' AND numero_documento = '21000002'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/men/4.jpg',
                       'classpath:/images/personas-demo/nicolas-torres.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/camila-herrera.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '11000003'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/women/6.jpg',
                       'classpath:/images/personas-demo/camila-herrera.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/diego-ramirez.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '11000004'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/men/5.jpg',
                       'classpath:/images/personas-demo/diego-ramirez.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/mariana-lopez.jpg'
WHERE tipo_documento = 'CE' AND numero_documento = '21000003'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/women/7.jpg',
                       'classpath:/images/personas-demo/mariana-lopez.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/andres-vargas.jpg'
WHERE tipo_documento = 'CE' AND numero_documento = '21000004'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/men/6.jpg',
                       'classpath:/images/personas-demo/andres-vargas.jpg'));

UPDATE personas SET foto_url = 'classpath:/images/personas-demo/sofia-castillo.jpg'
WHERE tipo_documento = 'CC' AND numero_documento = '11000005'
  AND (foto_url IS NULL OR TRIM(foto_url) = ''
       OR foto_url IN ('https://randomuser.me/api/portraits/women/10.jpg',
                       'classpath:/images/personas-demo/sofia-castillo.jpg'));
