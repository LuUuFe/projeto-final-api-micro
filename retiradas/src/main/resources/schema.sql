CREATE TABLE IF NOT EXISTS retiradas (
    pedido_id UUID PRIMARY KEY,
    kit_id BIGINT NOT NULL,
    quantidade INTEGER NOT NULL,
    solicitante VARCHAR(100) NOT NULL,
    status VARCHAR(15) NOT NULL
);
