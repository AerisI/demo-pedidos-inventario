-- V2: índices de apoyo a las consultas frecuentes

-- Acelera el listado de pedidos de una tienda filtrado por estado y ordenado/rangado por fecha de creación
-- (p. ej. pedidos CREADO de la tienda X del último mes).
CREATE INDEX IDX_PEDIDO_TIENDA_ESTADO_FECHA ON PEDIDO (TIENDA_ID, ESTADO, CREADO_EN);

-- Acelera la carga de las líneas de un pedido (detalle del pedido, cálculo de total y descuento de stock al confirmar).
CREATE INDEX IDX_LINEA_PEDIDO_PEDIDO ON LINEA_PEDIDO (PEDIDO_ID);

-- Acelera la consulta de alertas pendientes (ATENDIDA = 'N'), globales o de una tienda concreta.
CREATE INDEX IDX_ALERTA_ATENDIDA_TIENDA ON ALERTA_STOCK (ATENDIDA, TIENDA_ID);
