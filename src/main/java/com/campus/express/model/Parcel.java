package com.campus.express.model;

import com.campus.express.exception.BusinessException;

import java.time.Duration;
import java.time.LocalDateTime;

/** 包裹实体：入库时生成取件码，状态只能按 {@link ParcelStatus} 规则流转。 */
public class Parcel {
    private String id;
    private String trackingNo;
    private String station;
    private String shelfNo;
    private String receiverNo;
    private String receiverName;
    private String pickupCode;
    private double weight;
    private ParcelStatus status = ParcelStatus.IN_STATION;
    private LocalDateTime inboundTime = LocalDateTime.now();
    private LocalDateTime pickedTime;
    private String remark;

    /** 状态流转：不合法直接抛业务异常，避免 UI 层重复判断。 */
    public void transitionTo(ParcelStatus next) {
        if (!status.canTransferTo(next)) {
            throw new BusinessException("包裹 " + trackingNo + " 不能从「" + status.label() + "」变为「" + next.label() + "」");
        }
        this.status = next;
    }

    /** 站内停留小时数，用于超时提醒。 */
    public long stayHours() {
        LocalDateTime end = pickedTime != null ? pickedTime : LocalDateTime.now();
        LocalDateTime start = inboundTime != null ? inboundTime : end;
        return Math.max(0, Duration.between(start, end).toHours());
    }

    public String display() {
        return trackingNo + " / " + station + " / 取件码 " + pickupCode;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTrackingNo() {
        return trackingNo;
    }

    public void setTrackingNo(String trackingNo) {
        this.trackingNo = trackingNo;
    }

    public String getStation() {
        return station;
    }

    public void setStation(String station) {
        this.station = station;
    }

    public String getShelfNo() {
        return shelfNo;
    }

    public void setShelfNo(String shelfNo) {
        this.shelfNo = shelfNo;
    }

    public String getReceiverNo() {
        return receiverNo;
    }

    public void setReceiverNo(String receiverNo) {
        this.receiverNo = receiverNo;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public String getPickupCode() {
        return pickupCode;
    }

    public void setPickupCode(String pickupCode) {
        this.pickupCode = pickupCode;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    public ParcelStatus getStatus() {
        return status;
    }

    public void setStatus(ParcelStatus status) {
        this.status = status;
    }

    public LocalDateTime getInboundTime() {
        return inboundTime;
    }

    public void setInboundTime(LocalDateTime inboundTime) {
        this.inboundTime = inboundTime;
    }

    public LocalDateTime getPickedTime() {
        return pickedTime;
    }

    public void setPickedTime(LocalDateTime pickedTime) {
        this.pickedTime = pickedTime;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
