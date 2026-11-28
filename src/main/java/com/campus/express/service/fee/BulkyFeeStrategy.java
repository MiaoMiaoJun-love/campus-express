package com.campus.express.service.fee;

import com.campus.express.model.Parcel;

/** 大件代取：超过 5kg 加 2 元搬运费。 */
public class BulkyFeeStrategy implements PickupFeeStrategy {
    @Override
    public String name() {
        return "大件代取";
    }

    @Override
    public double calculate(Parcel parcel) {
        double fee = 3.0 + parcel.getWeight() * 0.5;
        if (parcel.getWeight() > 5) {
            fee += 2.0;
        }
        return Math.round(fee * 10) / 10.0;
    }
}
