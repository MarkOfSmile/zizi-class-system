package cn.fish.cloud.classbuddy.common.trace;

import com.alibaba.ttl.TransmittableThreadLocal;

public class Trace {
    private Trace() {
    }

    public static final TransmittableThreadLocal<LogTrace> LOG_TRACE = new TransmittableThreadLocal<>();
}
