-- O CNEFE tem textos maiores que os limites da V4 (ex.: DSC_MODIFICADOR com 47+ caracteres em SP).
-- Os campos de texto vindos do CNEFE passam a text, sem limite, para não perder dado na carga.
ALTER TABLE address_numbers
    ALTER COLUMN street_type     TYPE text,
    ALTER COLUMN street_title    TYPE text,
    ALTER COLUMN street_name     TYPE text,
    ALTER COLUMN street_full     TYPE text,
    ALTER COLUMN number_modifier TYPE text;
