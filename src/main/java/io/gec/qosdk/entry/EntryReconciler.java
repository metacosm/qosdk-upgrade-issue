package io.gec.qosdk.entry;

import io.javaoperatorsdk.operator.api.reconciler.Context;
import io.javaoperatorsdk.operator.api.reconciler.ControllerConfiguration;
import io.javaoperatorsdk.operator.api.reconciler.Reconciler;
import io.javaoperatorsdk.operator.api.reconciler.UpdateControl;
import io.javaoperatorsdk.operator.api.reconciler.dependent.Dependent;
import io.gec.qosdk.entry.dependent.EntryDependentResource;
import io.javaoperatorsdk.operator.api.config.informer.Informer;
import io.javaoperatorsdk.operator.api.reconciler.Workflow;
import java.time.Duration;

@ControllerConfiguration(informer = @Informer(name = EntryDependentResource.NAME))
@Workflow(dependents = {
  @Dependent(type = EntryDependentResource.class, name = EntryDependentResource.NAME)
})
public class EntryReconciler implements Reconciler<Entry> {

  @Override
  public UpdateControl<Entry> reconcile(Entry entry, Context<Entry> context) {
    return context.managedWorkflowAndDependentResourceContext().getWorkflowReconcileResult()
            .map(wrs -> {
              if (wrs.allDependentResourcesReady()) {
                updateStatusPojo(entry);
                return UpdateControl.patchStatus(entry);
              } else {
                final var duration = Duration.ofSeconds(1);
                return UpdateControl.<Entry>noUpdate().rescheduleAfter(duration);
              }
            }).orElseThrow();
  }
  
  private void updateStatusPojo(Entry entry) {
    EntryStatus status = new EntryStatus();
    status.setStatus("CREATED");
    entry.setStatus(status);
  }
}
