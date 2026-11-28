package com.campus.express.service.fee;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** 计费策略注册表：界面下拉框、业务层都用同一份名单，新增策略改这里一行。 */
public final class FeeStrategies {
    private final Map<String, PickupFeeStrategy> strategies = new LinkedHashMap<>();

    public FeeStrategies() {
        register(new StandardFeeStrategy());
        register(new UrgentFeeStrategy());
        register(new BulkyFeeStrategy());
    }

    public void register(PickupFeeStrategy strategy) {
        strategies.put(strategy.name(), strategy);
    }

    public PickupFeeStrategy get(String name) {
        PickupFeeStrategy s = strategies.get(name);
        if (s == null) {
            throw new IllegalArgumentException("未知的计费方式：" + name);
        }
        return s;
    }

    public Collection<PickupFeeStrategy> all() {
        return strategies.values();
    }

    public String[] names() {
        return strategies.keySet().toArray(new String[0]);
    }
}
