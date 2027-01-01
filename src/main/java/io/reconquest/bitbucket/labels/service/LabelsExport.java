package io.reconquest.bitbucket.labels.service;

import java.util.Dictionary;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import com.atlassian.activeobjects.external.ActiveObjects;
import com.atlassian.bitbucket.pull.PullRequest;
import com.atlassian.bitbucket.repository.Repository;
import com.atlassian.plugin.spring.scanner.annotation.imports.ComponentImport;

import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;

import io.reconquest.bitbucket.labels.Label;
import io.reconquest.bitbucket.labels.dao.LabelDao;
import jakarta.inject.Inject;
import jakarta.inject.Named;

/**
 * Tells other plugins the names of a pull request's labels. It is an OSGi service typed with Java's
 * and Bitbucket's classes only, found by its property, so a plugin that uses it needs nothing of
 * this one to build. It checks no permissions: the caller already holds the pull request.
 *
 * <p>It registers itself because Spring Scanner drops the properties of an {@code @ExportAsService}.
 */
@Named
public class LabelsExport
    implements Function<PullRequest, Set<String>>, InitializingBean, DisposableBean {
  static final String SERVICE_PROPERTY = "photoshelter.service";
  static final String SERVICE_NAME = "pull-request-labels";

  private final LabelDao labelDao;
  private ServiceRegistration<?> registration;

  @Inject
  public LabelsExport(@ComponentImport ActiveObjects ao) {
    this.labelDao = new LabelDao(ao);
  }

  @Override
  public void afterPropertiesSet() {
    register(FrameworkUtil.getBundle(LabelsExport.class).getBundleContext());
  }

  void register(BundleContext context) {
    Dictionary<String, Object> properties = new Hashtable<>();
    properties.put(SERVICE_PROPERTY, SERVICE_NAME);
    registration = context.registerService(Function.class, this, properties);
  }

  @Override
  public void destroy() {
    if (registration != null) {
      registration.unregister();
      registration = null;
    }
  }

  /** The names of the labels on the pull request, empty when it has none. */
  @Override
  public Set<String> apply(PullRequest pullRequest) {
    Repository repository = pullRequest.getToRef().getRepository();
    Set<String> names = new HashSet<>();
    for (Label label : labelDao.find(
        repository.getProject().getId(), repository.getId(), pullRequest.getId())) {
      names.add(label.getName());
    }
    names.removeIf(Objects::isNull);
    return names;
  }
}
