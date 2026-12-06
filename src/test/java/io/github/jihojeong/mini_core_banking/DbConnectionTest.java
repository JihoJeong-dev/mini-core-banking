package io.github.jihojeong.mini_core_banking;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class DbConnectionTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void oracle_connection_test() {
        Integer result = jdbcTemplate.queryForObject("SELECT 1 FROM dual", Integer.class);

        assertEquals(1, result);
    }
}