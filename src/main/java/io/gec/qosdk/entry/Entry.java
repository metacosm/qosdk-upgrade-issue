package io.gec.qosdk.entry;

import io.fabric8.kubernetes.api.model.Namespaced;
import io.fabric8.kubernetes.client.CustomResource;
import io.fabric8.kubernetes.model.annotation.Group;
import io.fabric8.kubernetes.model.annotation.Version;

@Group("gec.io")
@Version("v1")
public class Entry extends CustomResource<EntrySpec, EntryStatus> implements Namespaced {
}
