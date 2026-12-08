package br.com.all.zip.infrastructure.adapter.out.persistence;

import br.com.all.zip.domain.states.State;
import br.com.all.zip.domain.states.StateRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcStateRepository implements StateRepository {

    private static final String SELECT = "SELECT id, name, initials, ibge_code FROM states";

    private final JdbcClient jdbc;

    public JdbcStateRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<State> findAll() {
        return jdbc.sql(SELECT + " ORDER BY name").query(JdbcStateRepository::map).list();
    }

    @Override
    public Optional<State> findById(Integer id) {
        return jdbc.sql(SELECT + " WHERE id = :id").param("id", id).query(JdbcStateRepository::map).optional();
    }

    private static State map(ResultSet rs, int rowNum) throws SQLException {
        return new State(rs.getInt("id"), rs.getString("name"), rs.getString("initials"),
                JdbcZipCodeRepository.trim(rs.getString("ibge_code")));
    }
}
