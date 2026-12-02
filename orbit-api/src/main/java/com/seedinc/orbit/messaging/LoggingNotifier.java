package com.seedinc.orbit.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Development notifier: logs each notification instead of sending it. To deliver for real, add a Notifier bean
 * annotated {@code @Primary} that calls your providers.
 */
@Component
public class LoggingNotifier implements Notifier {

  private static final Logger LOG = LoggerFactory.getLogger(LoggingNotifier.class);

  @Override
  public void send(Channel channel, String to, String subject, String body) {
    LOG.info("[{}] to={} subject={}\n{}", channel, to, subject, body);
  }
}
