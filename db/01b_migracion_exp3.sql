-- =====================================================================
-- ms-usuarios · Migración Experiencia 3 (NO borra datos)
-- Úsalo solo si ya tenías la BD creada con el 01_usuarios.sql antiguo.
-- Si vas a crear la BD desde cero, basta con 01 -> 02 -> 03.
-- Agrega los campos de perfil que usa el FrontEnd: fecha de nacimiento, bio y color.
-- =====================================================================

ALTER TABLE USUARIO ADD (
    FECHA_NACIMIENTO DATE,
    BIO              VARCHAR2(160),
    COLOR            VARCHAR2(20)
);

UPDATE USUARIO SET FECHA_NACIMIENTO = DATE '1995-03-14', BIO = 'Cuido que el foro sea un buen lugar para conversar.', COLOR = '#5B4BDB' WHERE EMAIL = 'admin@foro.cl';
UPDATE USUARIO SET FECHA_NACIMIENTO = DATE '1998-07-02', BIO = 'Moderadora de día, gamer de noche.', COLOR = '#22C3A6' WHERE EMAIL = 'moderador@foro.cl';
UPDATE USUARIO SET FECHA_NACIMIENTO = DATE '2001-11-20', BIO = 'Programadora full stack y fan de las series cortas.', COLOR = '#E84A8A' WHERE EMAIL = 'sofia@foro.cl';
UPDATE USUARIO SET FECHA_NACIMIENTO = DATE '1999-05-09', BIO = 'Corredor amateur y coleccionista de indies.', COLOR = '#FF7A59' WHERE EMAIL = 'diego@foro.cl';
UPDATE USUARIO SET FECHA_NACIMIENTO = DATE '2000-02-17', BIO = 'Música, libros y café. En ese orden.', COLOR = '#F5A524' WHERE EMAIL = 'valentina@foro.cl';
UPDATE USUARIO SET COLOR = '#3A8DFF' WHERE COLOR IS NULL;

COMMIT;
