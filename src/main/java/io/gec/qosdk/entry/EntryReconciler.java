package io.gec.qosdk.entry;

import io.javaoperatorsdk.operator.api.reconciler.Context;
import io.javaoperatorsdk.operator.api.reconciler.ControllerConfiguration;
import io.javaoperatorsdk.operator.api.reconciler.ErrorStatusHandler;
import io.javaoperatorsdk.operator.api.reconciler.ErrorStatusUpdateControl;
import io.javaoperatorsdk.operator.api.reconciler.Reconciler;
import io.javaoperatorsdk.operator.api.reconciler.UpdateControl;
import io.javaoperatorsdk.operator.api.reconciler.dependent.Dependent;
import io.gec.qosdk.entry.dependent.EntryDependentResource;
import io.quarkus.logging.Log;
import java.time.Duration;

@ControllerConfiguration(dependents = {
  @Dependent(type = EntryDependentResource.class, name = EntryDependentResource.NAME)
})
public class EntryReconciler
  implements Reconciler<Entry>, ErrorStatusHandler<Entry> {

  @Override
  public UpdateControl<Entry> reconcile(Entry entry, Context<Entry> context) {
    return context.managedDependentResourceContext().getWorkflowReconcileResult()
            .map(wrs -> {
              if (wrs.allDependentResourcesReady()) {
                updateStatusPojo(entry);
                return UpdateControl.updateStatus(entry);
              } else {
                final var duration = Duration.ofSeconds(1);
                return UpdateControl.<Entry>noUpdate().rescheduleAfter(duration);
              }
            }).orElseThrow();
  }
  
  @Override
  public ErrorStatusUpdateControl<Entry> updateErrorStatus(Entry entry, Context<Entry> context, Exception e) {
    Log.error("updateErrorStatus", e);
    EntryStatus status = new EntryStatus();
    status.setStatus("ERROR: " + e.getMessage());
    entry.setStatus(status);
    return ErrorStatusUpdateControl.updateStatus(entry);
  }

  private void updateStatusPojo(Entry entry) {
    EntryStatus status = new EntryStatus();
    status.setStatus("CREATED");
    entry.setStatus(status);
  }
}
