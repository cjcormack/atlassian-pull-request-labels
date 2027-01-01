package io.reconquest.bitbucket.labels.service;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.List;
import java.util.function.Function;

import org.junit.Assert;
import org.junit.Test;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

public final class LabelsExportTest extends Assert {
  @Test
  @SuppressWarnings("unchecked")
  public void registersWhereWayfinderLooks() throws Exception {
    List<Object[]> registered = new ArrayList<>();
    List<String> calls = new ArrayList<>();
    ServiceRegistration<?> registration = (ServiceRegistration<?>) Proxy.newProxyInstance(
        getClass().getClassLoader(), new Class<?>[] {ServiceRegistration.class},
        (proxy, method, args) -> {
          calls.add(method.getName());
          return null;
        });
    BundleContext context = (BundleContext) Proxy.newProxyInstance(
        getClass().getClassLoader(), new Class<?>[] {BundleContext.class},
        (proxy, method, args) -> {
          assertEquals("registerService", method.getName());
          registered.add(args);
          return registration;
        });

    LabelsExport export = new LabelsExport(null);
    export.register(context);

    assertEquals(1, registered.size());
    assertEquals(Function.class, registered.get(0)[0]);
    assertSame(export, registered.get(0)[1]);
    assertTrue(FrameworkUtil.createFilter("(photoshelter.service=pull-request-labels)")
        .match((Dictionary<String, ?>) registered.get(0)[2]));

    export.destroy();
    export.destroy();
    assertEquals(List.of("unregister"), calls);
  }
}
