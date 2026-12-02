package com.seedinc.orbit.messaging;

/**
 * Delivers a notification. The default implementation (LoggingNotifier) writes to the log; replace it with a
 * bean that calls your e-mail / SMS / push / WhatsApp providers.
 */
public interface Notifier {

  /**
   * @param to e-mail address, phone number or device/install id, depending on the channel
   */
  void send(Channel channel, String to, String subject, String body);
}
