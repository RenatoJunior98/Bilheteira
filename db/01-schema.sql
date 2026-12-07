-- Bilheteira schema (MySQL 8; also loaded by the tests into H2 in MySQL mode).
-- Changes from the 2019 coursework version:
--   * utilizador.pass (plaintext) -> passHash (bcrypt) + role (USER / ADMIN)
--   * bilhete.codigo: random, unguessable ticket code (the numeric ID is no longer shown to users)
--   * evento.dia is a real DATETIME (was VARCHAR); prices are DECIMAL (were DOUBLE)
--   * UNIQUE(evento, zona) so a zone can't be attached to an event twice

CREATE TABLE estadio (
  estadioID     INT NOT NULL,
  imagemEstadio BLOB,
  PRIMARY KEY (estadioID)
);

CREATE TABLE zona (
  zonaID           INT NOT NULL,
  portao           INT NOT NULL,
  taxa             DECIMAL(4,2) NOT NULL,
  lugaresTotalZona INT NOT NULL,
  estadioID_zona   INT NOT NULL,
  PRIMARY KEY (zonaID),
  CONSTRAINT zona_estadio FOREIGN KEY (estadioID_zona) REFERENCES estadio (estadioID)
);

CREATE TABLE evento (
  eventoID  INT NOT NULL AUTO_INCREMENT,
  nome      VARCHAR(60) NOT NULL,
  dia       DATETIME NOT NULL,
  precoBase DECIMAL(8,2) NOT NULL,
  PRIMARY KEY (eventoID),
  CONSTRAINT evento_preco CHECK (precoBase > 0)
);

CREATE TABLE utilizador (
  userID     INT NOT NULL AUTO_INCREMENT,
  username   VARCHAR(30) NOT NULL,
  email      VARCHAR(100) NOT NULL,
  passHash   VARCHAR(60) NOT NULL,
  role       VARCHAR(10) NOT NULL DEFAULT 'USER',
  tempoConta TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (userID),
  CONSTRAINT utilizador_username UNIQUE (username),
  CONSTRAINT utilizador_role CHECK (role IN ('USER', 'ADMIN'))
);

CREATE TABLE evento_zona (
  eventoZonaID    INT NOT NULL AUTO_INCREMENT,
  eventoID_ev_zon INT NOT NULL,
  zonaID_ev_zon   INT NOT NULL,
  isIndisponivel  BOOLEAN NOT NULL DEFAULT FALSE,
  PRIMARY KEY (eventoZonaID),
  CONSTRAINT evento_zona_unique UNIQUE (eventoID_ev_zon, zonaID_ev_zon),
  CONSTRAINT evento_zona_evento FOREIGN KEY (eventoID_ev_zon) REFERENCES evento (eventoID),
  CONSTRAINT evento_zona_zona   FOREIGN KEY (zonaID_ev_zon) REFERENCES zona (zonaID)
);

CREATE TABLE bilhete (
  codigoBilhete        INT NOT NULL AUTO_INCREMENT,
  codigo               CHAR(10) NOT NULL,
  entrada              BOOLEAN NOT NULL DEFAULT FALSE,
  tempoBilhete         TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  userID_bilhete       INT NOT NULL,
  eventoZonaID_bilhete INT NOT NULL,
  isDevolvido          BOOLEAN NOT NULL DEFAULT FALSE,
  PRIMARY KEY (codigoBilhete),
  CONSTRAINT bilhete_codigo UNIQUE (codigo),
  CONSTRAINT bilhete_utilizador FOREIGN KEY (userID_bilhete) REFERENCES utilizador (userID),
  CONSTRAINT bilhete_evento_zona FOREIGN KEY (eventoZonaID_bilhete) REFERENCES evento_zona (eventoZonaID)
);
