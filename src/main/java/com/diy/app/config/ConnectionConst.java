package com.diy.app.config;

public abstract class ConnectionConst {
    public static final String H2_URL = "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1";
    public static final String H2_USERNAME = "sa";
    public static final String H2_PASSWORD = "";
    public static final int POOL_SIZE = 10;
}
