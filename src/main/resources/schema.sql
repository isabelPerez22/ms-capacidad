CREATE TABLE IF NOT EXISTS capacidades (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(50) NOT NULL,
  descripcion VARCHAR(90) NOT NULL
);

-- tecnologia_id no tiene FK porque las tecnologías viven en la base de ms-tecnologia
CREATE TABLE IF NOT EXISTS capacidad_tecnologia (
  capacidad_id BIGINT NOT NULL,
  tecnologia_id BIGINT NOT NULL,
  PRIMARY KEY (capacidad_id, tecnologia_id),
  CONSTRAINT fk_capacidad_tecnologia_capacidad FOREIGN KEY (capacidad_id) REFERENCES capacidades(id)
);
