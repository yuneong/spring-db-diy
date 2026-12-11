package com.diy.framework.jdbc.datasource;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class ConnectionPool implements DataSource {

    private final int poolSize;
    private final BlockingQueue<Connection> idleConnections;

    public ConnectionPool(String url, String username, String password, int poolSize) throws SQLException {
        this.poolSize = poolSize;
        this.idleConnections = new ArrayBlockingQueue<>(poolSize);
        for (int i = 0; i < poolSize; i++) {
            idleConnections.add(DriverManager.getConnection(url, username, password));
        }
    }

    @Override
    public Connection getConnection() throws SQLException {
        try {
            Connection realCon = idleConnections.poll(3, TimeUnit.SECONDS);
            if (realCon == null) {
                throw new SQLException("대기 시간이 지나 커넥션을 획득하지 못했습니다.");
            }
            return createProxy(realCon);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("커넥션 대기 중 인터럽트 발생", e);
        }
    }

    private Connection createProxy(Connection real) {
        AtomicBoolean returned = new AtomicBoolean(false); // 프록시마다 독립적인 반납 여부 플래그 값
        
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class[]{Connection.class},
                (proxy, method, args) -> {
                    String name = method.getName();

                    if (name.equals("close")) {
                        if (returned.compareAndSet(false, true)) { // 현재 false일 때만 true로 바꾸고 성공을 반환 (처음 한 번만 실행)
                            release(real);
                        }
                        return null;
                    }

                    if (name.equals("isClosed")) {
                        return returned.get() || real.isClosed(); // 사용자가 close()로 반납한 경우 || 물리 커넥션 자체가 끊긴 경우
                    }

                    if (returned.get()) {
                        throw new SQLException("이미 반납된 커넥션입니다.");
                    }

                    try {
                        return method.invoke(real, args); // 나머지는 원본에 위임
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }
    
    private void release(Connection real) throws SQLException {
        try {
            if (!real.getAutoCommit()) {
                real.rollback(); // 마무리 안 된 트랜잭션 버림
                real.setAutoCommit(true); // 기본값으로 복구
            }
            idleConnections.offer(real); // 초기화 된 상태로 커넥션 닫지 않고 풀에 반납
        } catch (SQLException e) {
            real.close(); // 초기화 실패 -> 커넥션 버림
            throw e;
        }
        
    }
}
