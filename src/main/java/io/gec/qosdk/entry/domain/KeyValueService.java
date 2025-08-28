package io.gec.qosdk.entry.domain;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class KeyValueService {

  private final Map<String, String> store = new HashMap<>();

  public KeyValue create(String aKey, String aValue) {
    if (store.containsKey(aKey)) {
      throw new IllegalStateException(String.format("Key %s exists", aKey));
    }
    store.put(aKey, aValue);
    return new KeyValue(aKey, aValue);
  }

  public Optional<KeyValue> read(String aKey) {
    if (store.containsKey(aKey)) {
      return Optional.of(new KeyValue(aKey, store.get(aKey)));
    }
    return Optional.empty();
  }

  public KeyValue update(KeyValue aKeyValue) {
    if (store.containsKey(aKeyValue.getKey())) {
      store.put(aKeyValue.getKey(), aKeyValue.getValue());
    } else {
      throw new IllegalStateException(String.format("Key %s not found", aKeyValue.getKey()));
    }
    return aKeyValue;
  }

  public void delete(String aKey) {
    store.remove(aKey);
  }

  public void clear() {
    store.clear();
  }
  
  public int size() {
    return store.size();
  }

}
