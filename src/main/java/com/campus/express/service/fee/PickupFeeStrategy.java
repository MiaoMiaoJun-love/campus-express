package com.campus.express.service.fee;

import com.campus.express.model.Parcel;

/**
 * 代取酬金计费策略接口（策略模式）。
 * 加一种计费方式只需要新增一个实现类，业务代码不改 —— 开闭原则。
 */
public interface PickupFeeStrategy {
    /** 策略名称，界面上显示在计费方式下拉框里。 */
    String name();

    /** 根据包裹信息算酬金（元）。 */
    double calculate(Parcel parcel);
}
