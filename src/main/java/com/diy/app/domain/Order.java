package com.diy.app.domain;

/**
 * 주문. 회원과의 연관관계 예제에 쓴다.
 * 테이블 이름이 orders 인 것은 order 가 SQL 예약어이기 때문이다.
 */
public class Order {

    private Long id;
    private String item;
    private int amount;

    public Order() {
    }

    public Order(final String item, final int amount) {
        this.item = item;
        this.amount = amount;
    }

    public Long getId() {
        return id;
    }

    public String getItem() {
        return item;
    }

    public int getAmount() {
        return amount;
    }

    public void setId(final Long id) {
        this.id = id;
    }

    public void setItem(final String item) {
        this.item = item;
    }

    public void setAmount(final int amount) {
        this.amount = amount;
    }

    @Override
    public String toString() {
        return "Order{id=" + id + ", item='" + item + "', amount=" + amount + '}';
    }
}
