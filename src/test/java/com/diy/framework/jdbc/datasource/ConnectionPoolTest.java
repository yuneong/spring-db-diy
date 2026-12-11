package com.diy.framework.jdbc.datasource;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import static com.diy.framework.jdbc.TestDbConst.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Slf4j
class ConnectionPoolTest {

    @Test
    @DisplayName("풀 사이즈만큼 커넥션을 꺼낼 수 있다")
    void getConnectionToPoolSize() throws SQLException {
        ConnectionPool cp = new ConnectionPool(H2_URL, H2_USERNAME, H2_PASSWORD, POOL_SIZE);
        BlockingQueue<Connection> idleConnections = new ArrayBlockingQueue<>(POOL_SIZE);
        for (int i = 0; i < POOL_SIZE; i++) {
            Connection con = cp.getConnection();
            idleConnections.add(con);
            log.info(con.toString());
        }
        assertEquals(POOL_SIZE, idleConnections.size());
        for (Connection con : idleConnections) {
            assertFalse(con.isClosed());
        }
    }

    @Test
    @DisplayName("풀이 비어 있으면 대기하다가 타임아웃 예외 발생")
    void throwsWhenPoolIsEmpty() throws SQLException {
        ConnectionPool cp = new ConnectionPool(H2_URL, H2_USERNAME, H2_PASSWORD, POOL_SIZE);
        for (int i = 0; i < POOL_SIZE; i++) {
            cp.getConnection();
        }

        assertThatThrownBy(cp::getConnection)
                .isInstanceOf(SQLException.class)
                .hasMessage("대기 시간이 지나 커넥션을 획득하지 못했습니다.");
    }

    @Test
    @DisplayName("close()하면 커넥션이 닫히는 것이 아니라 풀에 반납된다")
    void returnToPoolOnClose() throws SQLException {
        ConnectionPool cp = new ConnectionPool(H2_URL, H2_USERNAME, H2_PASSWORD, 1);
        Connection con = cp.getConnection();
        con.close();

        Connection newCon = cp.getConnection();
        assertThat(newCon).isNotNull();
    }

    @Test
    @DisplayName("close()를 여러번 호출해도 풀에는 한번만 반납된다")
    void returnToPoolOnlyOnce() throws SQLException, NoSuchFieldException, IllegalAccessException {
        ConnectionPool cp = new ConnectionPool(H2_URL, H2_USERNAME, H2_PASSWORD, 2);

        Connection con1 = cp.getConnection();
        Connection con2 = cp.getConnection();
        assertThat(idleCount(cp)).isEqualTo(0);

        con1.close();
        con1.close();

        assertThat(idleCount(cp)).isEqualTo(1);

        Connection con = cp.getConnection();
        assertThatThrownBy(cp::getConnection)
                .isInstanceOf(SQLException.class);

        con2.close();
        con.close();
    }

    @Test
    @DisplayName("반납된 커넥션은 다시 사용할 수 없다")
    void returnedConnectionCannotBeUsed() throws SQLException {
        ConnectionPool cp = new ConnectionPool(H2_URL, H2_USERNAME, H2_PASSWORD, 1);

        Connection con1 = cp.getConnection();
        con1.close();

        assertThat(con1.isClosed()).isTrue();
        assertThatThrownBy(con1::createStatement)
                .isInstanceOf(SQLException.class)
                .hasMessage("이미 반납된 커넥션입니다.");
    }

    @Test
    @DisplayName("커밋하지 않고 반납한 커넥션은 롤백 후 오토커밋 설정이 기본값으로 복구된다")
    void resetStateOnRelease() throws SQLException {
        ConnectionPool cp = new ConnectionPool(H2_URL, H2_USERNAME, H2_PASSWORD, 1);

        Connection con = null;
        Statement stmt = null;
        try {
            con = cp.getConnection();
            stmt = con.createStatement();
            stmt.execute("RUNSCRIPT FROM 'classpath:schema.sql'");
        } finally {
            if (stmt != null) stmt.close();
            if (con != null) con.close();
        }

        Connection con1 = null;
        Statement stmt1 = null;
        try {
            con1 = cp.getConnection();
            con1.setAutoCommit(false);
            stmt1 = con1.createStatement();
            stmt1.execute("insert into member(member_id, money) values ('memberA', 10000)");
        } finally {
            if (stmt1 != null) stmt1.close();
            if (con1 != null) con1.close(); // 커밋 없이 반납
        }

        Connection con2 = null;
        Statement stmt2 = null;
        ResultSet rs2 = null;
        try {
            con2 = cp.getConnection();
            assertThat(con2.getAutoCommit()).isTrue();

            stmt2 = con2.createStatement();
            rs2 = stmt2.executeQuery("select count(*) from member");
            rs2.next();
            assertThat(rs2.getInt(1)).isEqualTo(0);
        } finally {
            if (rs2 != null) rs2.close();
            if (stmt2 != null) stmt2.close();
            if (con2 != null) con2.close();
        }
    }

    private int idleCount(ConnectionPool cp) throws NoSuchFieldException, IllegalAccessException {
        Field field = ConnectionPool.class.getDeclaredField("idleConnections");
        field.setAccessible(true);
        return ((BlockingQueue<?>) field.get(cp)).size();
    }

}