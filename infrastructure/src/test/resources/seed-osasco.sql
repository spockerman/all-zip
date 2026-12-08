-- Amostra pequena da base para os testes de integração.
INSERT INTO states (id, name, initials) VALUES (26, 'São Paulo', 'SP');
INSERT INTO cities (id, state_id, name, slug) VALUES (9924, 26, 'Osasco', 'osasco'), (9870, 26, 'Barueri', 'barueri');
INSERT INTO districts (id, city_id, name, slug) VALUES (39452, 9924, 'Centro', 'centro');
INSERT INTO address_searchs (id, city_id, district_id, address, postal_code, latitude, longitude, ddd) VALUES
    (44276, 9924, 39452, 'Rua Felipe Ant', '06010-010', '-23.5298563', '-46.7751999', 11),
    (44277, 9924, 39452, 'Rua Duque de Caxias', '06010-020', '', '', 11),
    (49858, 9870, NULL, 'Rua Duque de Caxias', '06401-010', '-23.5085732', '-46.8740060', 11);
