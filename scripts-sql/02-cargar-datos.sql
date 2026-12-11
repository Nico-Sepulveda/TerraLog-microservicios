USE terralog_usuarios;
INSERT INTO usuarios (nombre, rut, correo, clave, rol, activo, cliente_id)
SELECT * FROM (
    SELECT 'Felipe Araneda Quiroz' AS nombre, '16.739.208-3' AS rut, 'faraneda@induztek.cl' AS correo, '$2a$10$H4I2bGq/.jxRGjoWUQfgjuhefPQdmIPEyGg4yy0U3iEmnCY47E8bC' AS clave, 'TECNICO' AS rol, 1 AS activo, NULL AS cliente_id
    UNION ALL SELECT 'Camila Becerra Vidal', '18.452.961-0', 'cbecerra@induztek.cl', '$2a$10$H4I2bGq/.jxRGjoWUQfgjuhefPQdmIPEyGg4yy0U3iEmnCY47E8bC', 'TECNICO', 1, NULL
    UNION ALL SELECT 'Joaquín Salinas Bravo', '17.093.847-K', 'jsalinas@induztek.cl', '$2a$10$H4I2bGq/.jxRGjoWUQfgjuhefPQdmIPEyGg4yy0U3iEmnCY47E8bC', 'TECNICO', 1, NULL
    UNION ALL SELECT 'Valentina Ortega Campos', '19.318.624-6', 'vortega@induztek.cl', '$2a$10$H4I2bGq/.jxRGjoWUQfgjuhefPQdmIPEyGg4yy0U3iEmnCY47E8bC', 'TECNICO', 1, NULL
    UNION ALL SELECT 'Isabel Mardones Cifuentes', '14.862.570-0', 'imardones@induztek.cl', '$2a$10$H4I2bGq/.jxRGjoWUQfgjuhefPQdmIPEyGg4yy0U3iEmnCY47E8bC', 'INGENIERO', 1, NULL
    UNION ALL SELECT 'Rodrigo Pizarro Mena', '15.927.413-6', 'rpizarro@induztek.cl', '$2a$10$H4I2bGq/.jxRGjoWUQfgjuhefPQdmIPEyGg4yy0U3iEmnCY47E8bC', 'INGENIERO', 1, NULL
    UNION ALL SELECT 'Héctor Bustamante Toro', '13.486.092-8', 'hbustamante@induztek.cl', '$2a$10$H4I2bGq/.jxRGjoWUQfgjuhefPQdmIPEyGg4yy0U3iEmnCY47E8bC', 'JEFE_TECNICO', 1, NULL
    UNION ALL SELECT 'Paola Villalobos Cárdenas', '16.204.835-K', 'pvillalobos@envpacifico.cl', '$2a$10$H4I2bGq/.jxRGjoWUQfgjuhefPQdmIPEyGg4yy0U3iEmnCY47E8bC', 'CLIENTE', 1, 1
    UNION ALL SELECT 'Gonzalo Sepúlveda Ibarra', '18.776.351-7', 'gsepulveda@losaromos.cl', '$2a$10$H4I2bGq/.jxRGjoWUQfgjuhefPQdmIPEyGg4yy0U3iEmnCY47E8bC', 'CLIENTE', 1, 4
    UNION ALL SELECT 'Natalia Escobar Fierro', '12.950.684-9', 'nescobar@cerroalto.cl', '$2a$10$H4I2bGq/.jxRGjoWUQfgjuhefPQdmIPEyGg4yy0U3iEmnCY47E8bC', 'CLIENTE', 1, 3
) AS datos
WHERE NOT EXISTS (SELECT 1 FROM usuarios);

USE terralog_clientes;
INSERT INTO clientes (razon_social, rut)
SELECT * FROM (
    SELECT 'Envasadora del Pacífico S.A.' AS razon_social, '76.482.915-8' AS rut
    UNION ALL SELECT 'Sanitaria Valle Central S.A.', '96.731.540-0'
    UNION ALL SELECT 'Minera Cerro Alto SpA', '77.105.362-9'
    UNION ALL SELECT 'Clínica Los Aromos Ltda.', '76.903.218-5'
    UNION ALL SELECT 'Cementos Lomas Blancas S.A.', '99.524.170-6'
    UNION ALL SELECT 'Data Center Andes Norte SpA', '78.214.635-1'
) AS datos
WHERE NOT EXISTS (SELECT 1 FROM clientes);
INSERT INTO instalaciones (cliente_id, nombre, comuna, observaciones_acceso)
SELECT * FROM (
    SELECT 1 AS cliente_id, 'Planta Lampa' AS nombre, 'Lampa' AS comuna, 'Inducción obligatoria de 30 min' AS observaciones_acceso
    UNION ALL SELECT 2, 'Planta Elevadora Sur', 'San Bernardo', 'Sala eléctrica subterránea, sin señal'
    UNION ALL SELECT 3, 'Faena Til Til', 'Til Til', 'Sin señal en toda la faena'
    UNION ALL SELECT 4, 'Edificio Clínico', 'La Florida', 'Cortes solo domingos 06:00–10:00'
    UNION ALL SELECT 5, 'Planta Molienda', 'Puente Alto', 'Uso obligatorio de respirador'
    UNION ALL SELECT 6, 'Site Huechuraba', 'Huechuraba', 'Acompañamiento permanente del cliente'
) AS datos
WHERE NOT EXISTS (SELECT 1 FROM instalaciones);

USE terralog_equipos;
INSERT INTO equipos (instalacion_id, tag, tipo, marca, nro_serie, anio, datos_placa, max_contactos)
SELECT * FROM (
    SELECT 1 AS instalacion_id, 'TR-01' AS tag, 'TRANSFORMADOR' AS tipo, 'Rhona' AS marca, 'RH-18733' AS nro_serie, 2012 AS anio, '1.500 kVA, 12 / 0,4 kV' AS datos_placa, NULL AS max_contactos
    UNION ALL SELECT 1, 'TR-02', 'TRANSFORMADOR', 'Rhona', 'RH-21904', 2017, '1.000 kVA, 12 / 0,4 kV', NULL
    UNION ALL SELECT 4, 'CEL-MT-03', 'CELDA_MT', 'Ormazabal', 'OR-77812', 2018, '12 kV, 630 A', 60
    UNION ALL SELECT 3, 'INT-52-1', 'INTERRUPTOR', 'Schneider', 'SE-449021', 2015, '23 kV, 1.250 A', 45
) AS datos
WHERE NOT EXISTS (SELECT 1 FROM equipos);

USE terralog_instrumentos;
INSERT INTO instrumentos (nombre, marca_modelo, nro_serie, vencimiento_calibracion)
SELECT * FROM (
    SELECT 'Megóhmetro 5 kV' AS nombre, 'Megger MIT525' AS marca_modelo, 'MIT-0045821' AS nro_serie, '2027-03-15' AS vencimiento_calibracion
    UNION ALL SELECT 'Megóhmetro 10 kV', 'Megger MIT1025', 'MIT-0071233', '2026-10-10'
    UNION ALL SELECT 'Medidor de relación (TTR)', 'Megger TTR300', 'TTR-30044', '2027-06-02'
    UNION ALL SELECT 'Micro-ohmímetro', 'Megger DLRO10X', 'DLR-10882', '2026-08-20'
    UNION ALL SELECT 'Equipo de inyección secundaria', 'Omicron CMC 356', 'CMC-HB411', '2027-01-05'
) AS datos
WHERE NOT EXISTS (SELECT 1 FROM instrumentos);

USE terralog_protocolos;
INSERT INTO protocolos (numero, equipo_id, tecnico_id, fecha_hora, temperatura, humedad, estado, resultado_global, formalizado_por_id, fecha_formalizacion)
SELECT * FROM (
    SELECT 'PT-2024-0312' AS numero, 1 AS equipo_id, 1 AS tecnico_id, '2024-09-14 10:30:00' AS fecha_hora, 18 AS temperatura, 55 AS humedad, 'FORMALIZADO' AS estado, 'APROBADO' AS resultado_global, 5 AS formalizado_por_id, '2024-09-15 10:30:00' AS fecha_formalizacion
    UNION ALL SELECT 'PT-2025-0288', 1, 2, '2025-09-13 10:30:00', 21, 48, 'FORMALIZADO', 'APROBADO', 5, '2025-09-14 10:30:00'
    UNION ALL SELECT 'PT-2026-0401', 1, 1, '2026-09-26 10:30:00', 19, 60, 'REGISTRADO_EN_TERRENO', 'OBSERVADO', NULL, NULL
) AS datos
WHERE NOT EXISTS (SELECT 1 FROM protocolos);

USE terralog_pruebas;
INSERT INTO pruebas (protocolo_id, tipo_prueba, instrumento_id, realizada, motivo_no_realizada, resultado, comentario)
SELECT * FROM (
    SELECT 1 AS protocolo_id, 'AISLACION_10_MIN' AS tipo_prueba, 1 AS instrumento_id, 1 AS realizada, NULL AS motivo_no_realizada, 'APROBADO' AS resultado, 'Devanado AT-T a 5 kV' AS comentario
    UNION ALL SELECT 2, 'AISLACION_10_MIN', 1, 1, NULL, 'APROBADO', 'Devanado AT-T a 5 kV'
    UNION ALL SELECT 3, 'AISLACION_10_MIN', 1, 1, NULL, 'OBSERVADO', 'Devanado AT-T a 5 kV'
) AS datos
WHERE NOT EXISTS (SELECT 1 FROM pruebas);
INSERT INTO mediciones (prueba_id, clave, nombre, valor, unidad, calculado)
SELECT * FROM (
    SELECT 1 AS prueba_id, 'lectura1' AS clave, 'Lectura a 1 min' AS nombre, 12500 AS valor, 'MΩ' AS unidad, 0 AS calculado
    UNION ALL SELECT 1, 'lectura10', 'Lectura a 10 min', 31250, 'MΩ', 0
    UNION ALL SELECT 1, 'tension', 'Tensión de prueba', 5, 'kV', 0
    UNION ALL SELECT 1, 'ip', 'Índice de polarización', 2.5, '', 1
    UNION ALL SELECT 2, 'lectura1', 'Lectura a 1 min', 9800, 'MΩ', 0
    UNION ALL SELECT 2, 'lectura10', 'Lectura a 10 min', 21560, 'MΩ', 0
    UNION ALL SELECT 2, 'tension', 'Tensión de prueba', 5, 'kV', 0
    UNION ALL SELECT 2, 'ip', 'Índice de polarización', 2.2, '', 1
    UNION ALL SELECT 3, 'lectura1', 'Lectura a 1 min', 6100, 'MΩ', 0
    UNION ALL SELECT 3, 'lectura10', 'Lectura a 10 min', 10980, 'MΩ', 0
    UNION ALL SELECT 3, 'tension', 'Tensión de prueba', 5, 'kV', 0
    UNION ALL SELECT 3, 'ip', 'Índice de polarización', 1.8, '', 1
) AS datos
WHERE NOT EXISTS (SELECT 1 FROM mediciones);