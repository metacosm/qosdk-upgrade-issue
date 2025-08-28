package io.gec.qosdk.entry.dependent;

public class ResourcePollerConfig {
    private final int pollPeriod;

    public ResourcePollerConfig(int pollPeriod) {
        this.pollPeriod = pollPeriod;
    }

    public int getPollPeriod() {
        return pollPeriod;
    }
}
