package com.campus.express.service.fee;

import com.campus.express.model.Parcel;

/** 加急代取：标准价 × 1.5 + 加急费 2 元，限时 1 小时内送达。 */
public class UrgentFeeStrategy implements PickupFeeStrategy {
    @Override
    public String name() {
        return "加急代取";
    }

    @Override
    public double calculate(Parcel parcel) {
        double base = 3.0 + parcel.getWeight() * 0.5;
        return Math.round((base * 1.5 + 2.0) * 10) / 10.0;
    }
}
