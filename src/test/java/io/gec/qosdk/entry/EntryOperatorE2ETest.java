package io.gec.qosdk.entry;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.inject.Inject;

import org.jboss.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.fabric8.kubernetes.api.model.ObjectMetaBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.gec.qosdk.entry.domain.KeyValue;
import io.javaoperatorsdk.operator.Operator;
import io.gec.qosdk.entry.domain.KeyValueService;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectSpy;
import java.util.concurrent.TimeUnit;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.MatcherAssert.assertThat;
import org.junit.jupiter.api.AfterAll;

@QuarkusTest
class EntryOperatorE2ETest {

  final static Logger log = Logger.getLogger(EntryOperatorE2ETest.class);
  private static boolean beforeAll = true;
  private static Operator afterAllOperator = null;

  @InjectSpy
  KeyValueService entryService;

  @Inject
  Operator operator;

  @Inject
  KubernetesClient client;

  @BeforeEach
  public void startOperator() {
    afterAllOperator = operator;
    if (beforeAll) {
      operator.start();
      beforeAll = false;
    }
  }

  @AfterEach
  public void clearEntries() {
    client.resources(Entry.class).delete();
    await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
      assertThat(client.resources(Entry.class).list().getItems().isEmpty(), is(true));
    });
    entryService.clear();
  }
  
  @AfterAll
  public static void stopOperator() {
    afterAllOperator.stop();
  }

  /**
   * This test shows a strait forward creation of key value entry.
   * Applying the custom resource definition calls the create method at the service.
   */
  @Test
  void shouldCreate() {
    String key = "key1";
    String value = "value1";
    Entry entry = new Entry();
    entry.setMetadata(new ObjectMetaBuilder()
      .withName(key)
      .withNamespace(client.getNamespace())
      .build());
    entry.setSpec(new EntrySpec().setValue(value));
    client.resource(entry).serverSideApply();
    log.info("Wait some seconds for expected resources to be created...");
    await().pollDelay(6, SECONDS).atMost(10, SECONDS).untilAsserted(() -> {
      Entry createdEntry = client.resources(Entry.class)
        .inNamespace(entry.getMetadata().getNamespace())
        .withName(entry.getMetadata().getName()).get();
      assertThat(createdEntry.getStatus(), is(notNullValue()));
      assertThat(createdEntry.getStatus().getStatus(), equalTo("CREATED"));
    });
    verify(entryService, times(1)).create(eq(key), eq(value));
    verify(entryService, times(2)).read(eq(key));
    verifyNoMoreInteractions(entryService);
    //the created entry corresponds to the crd
    assertThat(entryService.read(key).get(), is(new KeyValue(key, value)));
  }
  
  /**
   * This test shows that the operator takes externally generated entries 
   * under its control and performs an update on them.
   */
  @Test
  void shouldUpdateExistingEntry() {
    String key = "key1";
    String value = "value1";
    //first we create an entry in the service
    entryService.create(key, "anotherValue");
    Entry entry = new Entry();
    entry.setMetadata(new ObjectMetaBuilder()
      .withName(key)
      .withNamespace(client.getNamespace())
      .build());
    entry.setSpec(new EntrySpec().setValue(value));
    //now we apply a crd with same key
    client.resource(entry).serverSideApply();
    log.info("Waiting some seconds for expected resources to be created...");
    await().pollDelay(6, SECONDS).atMost(10, SECONDS).untilAsserted(() -> {
      Entry createdEntry = client.resources(Entry.class)
        .inNamespace(entry.getMetadata().getNamespace())
        .withName(entry.getMetadata().getName()).get();
      assertThat(createdEntry.getStatus(), is(notNullValue()));
      assertThat(createdEntry.getStatus().getStatus(), equalTo("CREATED"));
    });
    verify(entryService, times(1)).create(eq(key), eq("anotherValue"));
    verify(entryService, times(1)).update(eq(new KeyValue(key, value)));
    verify(entryService, times(2)).read(eq(key));
    verifyNoMoreInteractions(entryService);
    //the created entry corresponds to the crd
    assertThat(entryService.read(key).get(), is(new KeyValue(key, value)));
  }
  
  /**
   * This test demonstrates that the operator corrects entries under its control 
   * when they are changed externally.
   */
  @Test
  void shouldUndoForeignUpdates() {
    String key = "key1";
    String value = "value1";
    Entry entry = new Entry();
    entry.setMetadata(new ObjectMetaBuilder()
      .withName(key)
      .withNamespace(client.getNamespace())
      .build());
    entry.setSpec(new EntrySpec().setValue(value));
    client.resource(entry).serverSideApply();
    log.info("Waiting some seconds for expected resources to be created...");
    await().pollDelay(6, SECONDS).atMost(10, SECONDS).untilAsserted(() -> {
      Entry createdEntry = client.resources(Entry.class)
        .inNamespace(entry.getMetadata().getNamespace())
        .withName(entry.getMetadata().getName()).get();
      assertThat(createdEntry.getStatus(), is(notNullValue()));
      assertThat(createdEntry.getStatus().getStatus(), equalTo("CREATED"));
    });
    log.info("Update the controlled key value entry...");
    entryService.update(new KeyValue(key, "anotherValue"));
    log.info("Waiting some seconds for expected resource to be re-updated...");
    await().pollDelay(6, SECONDS).atMost(10, SECONDS).untilAsserted(() -> {
      Entry createdEntry = client.resources(Entry.class)
        .inNamespace(entry.getMetadata().getNamespace())
        .withName(entry.getMetadata().getName()).get();
      assertThat(createdEntry.getStatus(), is(notNullValue()));
      assertThat(createdEntry.getStatus().getStatus(), equalTo("CREATED"));
    });
    verify(entryService, times(1)).create(eq(key), eq(value));
    verify(entryService, times(1)).update(eq(new KeyValue(key, "anotherValue")));
    verify(entryService, times(1)).update(eq(new KeyValue(key, value)));
    verify(entryService, atLeast(3)).read(eq(key));
    verifyNoMoreInteractions(entryService);
    //the created entry corresponds to the crd
    assertThat(entryService.read(key).get(), is(new KeyValue(key, value)));
  }
  
}
