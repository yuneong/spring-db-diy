package com.diy.app.domain;

/**
 * 회원. money 는 계좌 잔액이며 트랜잭션 예제(계좌 이체)에 쓴다.
 */
public class Member {

    private String memberId;
    private int money;

    public Member() {
    }

    public Member(final String memberId, final int money) {
        this.memberId = memberId;
        this.money = money;
    }

    public String getMemberId() {
        return memberId;
    }

    public int getMoney() {
        return money;
    }

    public void setMemberId(final String memberId) {
        this.memberId = memberId;
    }

    public void setMoney(final int money) {
        this.money = money;
    }

    @Override
    public String toString() {
        return "Member{memberId='" + memberId + "', money=" + money + '}';
    }
}
