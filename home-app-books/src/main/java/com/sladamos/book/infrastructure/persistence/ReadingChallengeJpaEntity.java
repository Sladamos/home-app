package com.sladamos.book.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "reading_challenge")
public class ReadingChallengeJpaEntity {

    @Id
    @Column(name = "challenge_year")
    private Integer year;

    @Column(name = "book_goal", nullable = false)
    private int bookGoal;

    @Column(name = "page_goal")
    private Integer pageGoal;

    protected ReadingChallengeJpaEntity() {}

    public ReadingChallengeJpaEntity(Integer year) {
        this.year = year;
    }

    public Integer getYear() {
        return year;
    }

    public int getBookGoal() {
        return bookGoal;
    }

    public void setBookGoal(int bookGoal) {
        this.bookGoal = bookGoal;
    }

    public Integer getPageGoal() {
        return pageGoal;
    }

    public void setPageGoal(Integer pageGoal) {
        this.pageGoal = pageGoal;
    }
}
