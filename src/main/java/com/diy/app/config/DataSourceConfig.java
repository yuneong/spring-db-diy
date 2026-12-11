package com.diy.app.config;

import com.diy.framework.context.annotation.Bean;
import com.diy.framework.context.annotation.Component;
import com.diy.framework.jdbc.datasource.ConnectionPool;
import com.diy.framework.jdbc.datasource.DataSource;

import java.sql.SQLException;

import static com.diy.app.config.ConnectionConst.*;

@Component
public class DataSourceConfig {

    @Bean
    public DataSource dataSource() throws SQLException {
        return new ConnectionPool(H2_URL, H2_USERNAME, H2_PASSWORD, POOL_SIZE);
    }
}
