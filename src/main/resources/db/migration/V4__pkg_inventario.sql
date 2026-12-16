-- V4: paquete PKG_INVENTARIO (responsabilidad única: stock por producto y tienda).
-- Ningún subprograma hace COMMIT ni ROLLBACK: la transacción la controla quien llama.

CREATE OR REPLACE PACKAGE PKG_INVENTARIO AS
    -- Unidades disponibles; 0 si no existe fila de stock.
    FUNCTION disponibilidad(p_producto_id NUMBER, p_tienda_id NUMBER) RETURN NUMBER;

    -- Descuenta stock. -20001 si no hay fila o no alcanza. Crea alerta si queda bajo el mínimo.
    PROCEDURE reservar_stock(p_producto_id NUMBER, p_tienda_id NUMBER, p_cantidad NUMBER);

    -- Devuelve stock. -20001 si no existe la fila de stock.
    PROCEDURE liberar_stock(p_producto_id NUMBER, p_tienda_id NUMBER, p_cantidad NUMBER);

    -- Suma stock y marca como atendidas las alertas abiertas del producto y tienda.
    PROCEDURE reponer_stock(p_producto_id NUMBER, p_tienda_id NUMBER, p_cantidad NUMBER);
END PKG_INVENTARIO;
/

CREATE OR REPLACE PACKAGE BODY PKG_INVENTARIO AS

    FUNCTION disponibilidad(p_producto_id NUMBER, p_tienda_id NUMBER) RETURN NUMBER IS
        v_cantidad STOCK.CANTIDAD%TYPE;
    BEGIN
        SELECT CANTIDAD
          INTO v_cantidad
          FROM STOCK
         WHERE PRODUCTO_ID = p_producto_id
           AND TIENDA_ID = p_tienda_id;
        RETURN v_cantidad;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            RETURN 0;
    END disponibilidad;

    PROCEDURE reservar_stock(p_producto_id NUMBER, p_tienda_id NUMBER, p_cantidad NUMBER) IS
        v_cantidad STOCK.CANTIDAD%TYPE;
        v_minimo   STOCK.STOCK_MINIMO%TYPE;
        v_nueva    NUMBER;
        v_abiertas NUMBER;
    BEGIN
        BEGIN
            SELECT CANTIDAD, STOCK_MINIMO
              INTO v_cantidad, v_minimo
              FROM STOCK
             WHERE PRODUCTO_ID = p_producto_id
               AND TIENDA_ID = p_tienda_id
               FOR UPDATE;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20001,
                    'Stock insuficiente: no existe stock del producto ' || p_producto_id
                    || ' en la tienda ' || p_tienda_id);
        END;

        IF v_cantidad < p_cantidad THEN
            RAISE_APPLICATION_ERROR(-20001,
                'Stock insuficiente del producto ' || p_producto_id || ' en la tienda '
                || p_tienda_id || ': disponible ' || v_cantidad || ', solicitado ' || p_cantidad);
        END IF;

        v_nueva := v_cantidad - p_cantidad;

        UPDATE STOCK
           SET CANTIDAD = v_nueva
         WHERE PRODUCTO_ID = p_producto_id
           AND TIENDA_ID = p_tienda_id;

        IF v_nueva < v_minimo THEN
            -- Evita duplicar alertas mientras haya una abierta para el mismo producto y tienda.
            SELECT COUNT(*)
              INTO v_abiertas
              FROM ALERTA_STOCK
             WHERE PRODUCTO_ID = p_producto_id
               AND TIENDA_ID = p_tienda_id
               AND ATENDIDA = 'N';

            IF v_abiertas = 0 THEN
                INSERT INTO ALERTA_STOCK (PRODUCTO_ID, TIENDA_ID, CANTIDAD_ACTUAL, STOCK_MINIMO)
                VALUES (p_producto_id, p_tienda_id, v_nueva, v_minimo);
            END IF;
        END IF;
    END reservar_stock;

    PROCEDURE liberar_stock(p_producto_id NUMBER, p_tienda_id NUMBER, p_cantidad NUMBER) IS
    BEGIN
        UPDATE STOCK
           SET CANTIDAD = CANTIDAD + p_cantidad
         WHERE PRODUCTO_ID = p_producto_id
           AND TIENDA_ID = p_tienda_id;

        IF SQL%ROWCOUNT = 0 THEN
            RAISE_APPLICATION_ERROR(-20001,
                'No existe stock del producto ' || p_producto_id || ' en la tienda ' || p_tienda_id
                || ': no se puede liberar');
        END IF;
    END liberar_stock;

    PROCEDURE reponer_stock(p_producto_id NUMBER, p_tienda_id NUMBER, p_cantidad NUMBER) IS
    BEGIN
        UPDATE STOCK
           SET CANTIDAD = CANTIDAD + p_cantidad
         WHERE PRODUCTO_ID = p_producto_id
           AND TIENDA_ID = p_tienda_id;

        IF SQL%ROWCOUNT = 0 THEN
            RAISE_APPLICATION_ERROR(-20001,
                'No existe stock del producto ' || p_producto_id || ' en la tienda ' || p_tienda_id
                || ': no se puede reponer');
        END IF;

        UPDATE ALERTA_STOCK
           SET ATENDIDA = 'S'
         WHERE PRODUCTO_ID = p_producto_id
           AND TIENDA_ID = p_tienda_id
           AND ATENDIDA = 'N';
    END reponer_stock;

END PKG_INVENTARIO;
/
