package com.diy.app.repository;

import com.diy.app.domain.Member;
import com.diy.framework.jdbc.datasource.DataSource;
import com.diy.framework.jdbc.datasource.DriverManagerDataSource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.NoSuchElementException;

import static com.diy.app.config.ConnectionConst.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Slf4j
class MemberRepositoryTest {

//    private MemberRepository repository;
    private MemberRepository2 repository;

    @BeforeEach
    void setUp() throws SQLException {
        DataSource dataSource = new DriverManagerDataSource(H2_URL, H2_USERNAME, H2_PASSWORD);
//        repository = new MemberRepository(dataSource);
        repository = new MemberRepository2(dataSource);

        Connection con = null;
        Statement stmt = null;

        try {
            con = dataSource.getConnection();
            stmt = con.createStatement();
            stmt.execute("RUNSCRIPT FROM 'classpath:schema.sql'");
        } catch (SQLException e) {
            log.error("db error", e);
            throw e;
        } finally {
            if (stmt != null) stmt.close();
            if (con != null) con.close();
        }
    }

    @Test
    @DisplayName("member 저장, 조회, 수정, 삭제")
    void crud() throws SQLException {
        Member member = new Member("memberA", 10000);

        // save
        Member saveMember = repository.save(member);

        assertThat(saveMember.getMemberId()).isEqualTo(member.getMemberId());
        assertThat(saveMember.getMoney()).isEqualTo(member.getMoney());

        // read
        Member readMember = repository.findByMemberId(member.getMemberId());
        assertThat(readMember.getMemberId()).isEqualTo(member.getMemberId());
        assertThat(readMember.getMoney()).isEqualTo(member.getMoney());

        // update (money: 10000 -> 5000)
        repository.update(member.getMemberId(), 5000);
        Member updateMember = repository.findByMemberId(member.getMemberId());
        assertThat(updateMember.getMemberId()).isEqualTo(member.getMemberId());
        assertThat(updateMember.getMoney()).isEqualTo(5000);

        // delete
        repository.delete(member.getMemberId());
        assertThatThrownBy(() -> repository.findByMemberId(member.getMemberId()))
                .isInstanceOf(NoSuchElementException.class);
    }

}