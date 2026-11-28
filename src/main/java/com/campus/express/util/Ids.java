package com.campus.express.util;

import java.security.SecureRandom;
import java.util.Random;

/** 编号生成：取件码 6 位数字，委托编号 T00001 递增，包裹编号由数据库最大号 +1。 */
public final class Ids {
    private static final Random RANDOM = new SecureRandom();

    private Ids() {
    }

    public static String pickupCode() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    public static String taskId(long seq) {
        return String.format("T%05d", seq);
    }

    public static String parcelId(long seq) {
        return String.format("P%06d", seq);
    }
}
