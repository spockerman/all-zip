package br.com.all.zip.infrastructure.adapter.out.persistence;

import br.com.all.zip.domain.cities.City;
import br.com.all.zip.domain.cities.CityRepository;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcCityRepository implements CityRepository {

    private static final String SELECT = """
            SELECT c.id, c.name, c.slug, c.ibge_code, s.id AS state_id, s.name AS state_name,
                   s.initials AS state_initials
            FROM cities c
            JOIN states s ON s.id = c.state_id
            """;

    private final JdbcClient jdbc;

    public JdbcCityRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<City> findById(Integer id) {
        return jdbc.sql(SELECT + " WHERE c.id = :id").param("id", id).query(JdbcCityRepository::map).optional();
    }

    @Override
    public PageResult<City> search(Integer stateId, String nameQuery, PageQuery page) {
        var conditions = new ArrayList<String>();
        Map<String, Object> params = new LinkedHashMap<>();
        if (stateId != null) {
            conditions.add("c.state_id = :stateId");
            params.put("stateId", stateId);
        }
        if (nameQuery != null) {
            conditions.add("unaccent(lower(c.name)) LIKE '%' || unaccent(lower(:q)) || '%'");
            params.put("q", nameQuery.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_"));
        }
        var where = conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);

        var total = jdbc.sql("SELECT count(*) FROM cities c" + where).params(params).query(Long.class).single();
        var items = jdbc.sql(SELECT + where + " ORDER BY c.name, c.id LIMIT :limit OFFSET :offset")
                .params(params)
                .param("limit", page.size())
                .param("offset", page.offset())
                .query(JdbcCityRepository::map)
                .list();
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    @Override
    public List<City> findAll() {
        return jdbc.sql(SELECT + " ORDER BY c.id").query(JdbcCityRepository::map).list();
    }

    @Override
    public void updateIbgeCode(Integer cityId, String ibgeCode) {
        jdbc.sql("UPDATE cities SET ibge_code = :code WHERE id = :id")
                .param("code", ibgeCode)
                .param("id", cityId)
                .update();
    }

    private static City map(ResultSet rs, int rowNum) throws SQLException {
        return new City(rs.getInt("id"), rs.getString("name"), rs.getString("slug"),
                JdbcZipCodeRepository.trim(rs.getString("ibge_code")),
                rs.getInt("state_id"), rs.getString("state_name"), rs.getString("state_initials"));
    }
}
