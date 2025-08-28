package io.gec.qosdk.entry;

import io.javaoperatorsdk.operator.api.ObservedGenerationAwareStatus;

public class EntryStatus extends ObservedGenerationAwareStatus {

  private String status;
  private String value;

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

}
