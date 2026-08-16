package com.fastmapper;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class QueryBuilder<T> {

    private final Class<T> targetRecord;
    private final String table;
    private final List<String> whereClauses = new ArrayList<>();
    private final List<Object> params = new ArrayList<>();

    private QueryBuilder(Class<T> targetRecord, String table) {
        this.targetRecord = targetRecord;
        this.table = table;
    }

    public static <T> QueryBuilder<T> selectFrom(Class<T> recordClass, String table) {
        return new QueryBuilder<>(recordClass, table);
    }

    public QueryBuilder<T> where(String condition, Object value) {
        whereClauses.add(condition);
        params.add(value);
        return this;
    }

    public String buildSql() {
        StringBuilder sql = new StringBuilder("SELECT * FROM ").append(table);
        if (!whereClauses.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", whereClauses));
        }
        return sql.toString();
    }

    public List<T> execute(Connection conn) throws SQLException {
        String sql = buildSql();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return FastMapper.of(targetRecord).mapResultSet(rs);
            }
        }
    }
}
