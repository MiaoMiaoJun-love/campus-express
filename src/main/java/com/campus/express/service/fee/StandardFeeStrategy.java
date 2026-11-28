package com.campus.express.service.fee;

import com.campus.express.model.Parcel;

/** 标准代取：起步价 3 元 + 重量费，适合日常小件。 */
public class StandardFeeStrategy implements PickupFeeStrategy {
    @Override
    public String name() {
        return "标准代取";
    }

    @Override
    public double calculate(Parcel parcel) {
        double fee = 3.0 + parcel.getWeight() * 0.5;
        return Math.round(fee * 10) / 10.0;
    }
}
