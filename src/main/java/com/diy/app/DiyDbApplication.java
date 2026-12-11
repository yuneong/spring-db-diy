package com.diy.app;

import com.diy.app.domain.Member;
import com.diy.app.repository.MemberRepository2;
import com.diy.framework.context.ApplicationContext;
import com.diy.framework.jdbc.datasource.DataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * 웹 서버 없이 컨테이너만 띄우는 실행 진입점.
 * 주차가 진행되면서 여기서 확인할 내용이 늘어난다.
 */
public class DiyDbApplication {

    public static void main(final String[] args) throws SQLException {
        final ApplicationContext applicationContext = new ApplicationContext("com.diy");
        applicationContext.initialize();

        System.out.println("컨테이너 초기화 완료");

        DataSource dataSource = applicationContext.getBean(DataSource.class);
        System.out.println("dataSource = " + dataSource.getClass());

        MemberRepository2 repository = applicationContext.getBean(MemberRepository2.class);

        Connection con = null;
        Statement stmt = null;
        try {
            con = dataSource.getConnection();
            stmt = con.createStatement();
            stmt.execute("RUNSCRIPT FROM 'classpath:schema.sql'");
        } finally {
            if (stmt != null) stmt.close();
            if (con != null) con.close();
        }

        repository.save(new Member("memberA", 10000));
        Member found = repository.findByMemberId("memberA");
        System.out.println("found = " + found.getMemberId() + ", " + found.getMoney());
    }
}
