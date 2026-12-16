-- V5: paquete PKG_PEDIDOS (responsabilidad única: ciclo de vida del pedido).
-- Delega el stock en PKG_INVENTARIO. Ningún subprograma hace COMMIT ni ROLLBACK.

CREATE OR REPLACE PACKAGE PKG_PEDIDOS AS
    -- Suma de CANTIDAD * PRECIO_UNITARIO más IVA, redondeada a 2 decimales.
    FUNCTION calcular_total(p_pedido_id NUMBER) RETURN NUMBER;

    -- Exige ESTADO = 'CREADO' (-20002 si no), reserva el stock de cada línea y confirma.
    PROCEDURE confirmar_pedido(p_pedido_id NUMBER);

    -- Libera el stock si estaba CONFIRMADO y deja ESTADO = 'CANCELADO' (-20002 si ya estaba cancelado).
    PROCEDURE cancelar_pedido(p_pedido_id NUMBER);
END PKG_PEDIDOS;
/

CREATE OR REPLACE PACKAGE BODY PKG_PEDIDOS AS

    -- Tasa de IVA aplicada al subtotal del pedido (19 %).
    c_iva CONSTANT NUMBER := 0.19;

    FUNCTION calcular_total(p_pedido_id NUMBER) RETURN NUMBER IS
        v_subtotal NUMBER;
    BEGIN
        SELECT NVL(SUM(CANTIDAD * PRECIO_UNITARIO), 0)
          INTO v_subtotal
          FROM LINEA_PEDIDO
         WHERE PEDIDO_ID = p_pedido_id;
        RETURN ROUND(v_subtotal * (1 + c_iva), 2);
    END calcular_total;

    PROCEDURE confirmar_pedido(p_pedido_id NUMBER) IS
        v_estado    PEDIDO.ESTADO%TYPE;
        v_tienda_id PEDIDO.TIENDA_ID%TYPE;
    BEGIN
        BEGIN
            SELECT ESTADO, TIENDA_ID
              INTO v_estado, v_tienda_id
              FROM PEDIDO
             WHERE ID = p_pedido_id
               FOR UPDATE;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20002, 'El pedido ' || p_pedido_id || ' no existe');
        END;

        IF v_estado <> 'CREADO' THEN
            RAISE_APPLICATION_ERROR(-20002,
                'El pedido ' || p_pedido_id || ' no se puede confirmar: estado ' || v_estado);
        END IF;

        FOR linea IN (SELECT PRODUCTO_ID, CANTIDAD
                        FROM LINEA_PEDIDO
                       WHERE PEDIDO_ID = p_pedido_id
                       ORDER BY PRODUCTO_ID) LOOP
            PKG_INVENTARIO.reservar_stock(linea.PRODUCTO_ID, v_tienda_id, linea.CANTIDAD);
        END LOOP;

        UPDATE PEDIDO
           SET TOTAL = calcular_total(p_pedido_id),
               ESTADO = 'CONFIRMADO',
               CONFIRMADO_EN = SYSTIMESTAMP
         WHERE ID = p_pedido_id;
    END confirmar_pedido;

    PROCEDURE cancelar_pedido(p_pedido_id NUMBER) IS
        v_estado    PEDIDO.ESTADO%TYPE;
        v_tienda_id PEDIDO.TIENDA_ID%TYPE;
    BEGIN
        BEGIN
            SELECT ESTADO, TIENDA_ID
              INTO v_estado, v_tienda_id
              FROM PEDIDO
             WHERE ID = p_pedido_id
               FOR UPDATE;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20002, 'El pedido ' || p_pedido_id || ' no existe');
        END;

        IF v_estado = 'CANCELADO' THEN
            RAISE_APPLICATION_ERROR(-20002, 'El pedido ' || p_pedido_id || ' ya está cancelado');
        END IF;

        IF v_estado = 'CONFIRMADO' THEN
            FOR linea IN (SELECT PRODUCTO_ID, CANTIDAD
                            FROM LINEA_PEDIDO
                           WHERE PEDIDO_ID = p_pedido_id
                           ORDER BY PRODUCTO_ID) LOOP
                PKG_INVENTARIO.liberar_stock(linea.PRODUCTO_ID, v_tienda_id, linea.CANTIDAD);
            END LOOP;
        END IF;

        UPDATE PEDIDO
           SET ESTADO = 'CANCELADO'
         WHERE ID = p_pedido_id;
    END cancelar_pedido;

END PKG_PEDIDOS;
/
