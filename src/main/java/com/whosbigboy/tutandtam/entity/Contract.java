package com.whosbigboy.tutandtam.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "contracts")
public class Contract {

    @Id
    @Column(name = "uuid", length = 36)
    private String id;

    @Column(name = "num", nullable = false, unique = true, length = 100)
    private String number;

    @Column(name = "tour_uuid", length = 36)
    private String tourId;

    @Column(name = "group_uuid", length = 36)
    private String groupId;

    @Column(name = "requested_start_date")
    private Instant requestedStartDate;

    @Column(name = "requested_guide_uuid", length = 36)
    private String requestedGuideId;

    @Column(name = "tourists_count")
    private Integer touristsCount;

    @Column(name = "customer_tg_username", length = 100)
    private String customerTgUsername;

    @Column(name = "customer_email", length = 100)
    private String customerEmail;

    @Column(name = "buyer_tourist_uuid", length = 36)
    private String buyerTouristId;

    @Column(name = "total_price", precision = 12, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "notification_sent_at")
    private Instant notificationSentAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public String getTourId() {
        return tourId;
    }

    public void setTourId(String tourId) {
        this.tourId = tourId;
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    public Instant getRequestedStartDate() {
        return requestedStartDate;
    }

    public void setRequestedStartDate(Instant requestedStartDate) {
        this.requestedStartDate = requestedStartDate;
    }

    public String getRequestedGuideId() {
        return requestedGuideId;
    }

    public void setRequestedGuideId(String requestedGuideId) {
        this.requestedGuideId = requestedGuideId;
    }

    public Integer getTouristsCount() {
        return touristsCount;
    }

    public void setTouristsCount(Integer touristsCount) {
        this.touristsCount = touristsCount;
    }

    public String getCustomerTgUsername() {
        return customerTgUsername;
    }

    public void setCustomerTgUsername(String customerTgUsername) {
        this.customerTgUsername = customerTgUsername;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public String getBuyerTouristId() {
        return buyerTouristId;
    }

    public void setBuyerTouristId(String buyerTouristId) {
        this.buyerTouristId = buyerTouristId;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(Instant paidAt) {
        this.paidAt = paidAt;
    }

    public Instant getNotificationSentAt() {
        return notificationSentAt;
    }

    public void setNotificationSentAt(Instant notificationSentAt) {
        this.notificationSentAt = notificationSentAt;
    }
}
