/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.camel.component.atmosphere.websocket;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.camel.Exchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads and writes the WebSocket headers.
 * <p>
 * Since CVE-2026-71300 the headers are Camel prefixed, so that transports filter them. The legacy {@code websocket.*}
 * headers are still set by the consumer and honoured by the producer, so that existing routes keep working; the HTTP
 * header filter strategies strip them from inbound requests. Set the {@link WebsocketConstants#LEGACY_HEADERS_PROPERTY}
 * system property to {@code false} to disable them.
 */
final class WebsocketHeaders {

    private static final Logger LOG = LoggerFactory.getLogger(WebsocketHeaders.class);
    private static final AtomicBoolean LEGACY_WARNED = new AtomicBoolean();
    private static final String ORIGINAL_SUFFIX = "Original";

    private WebsocketHeaders() {
        // Utility class
    }

    static boolean isLegacyEnabled() {
        return !"false".equalsIgnoreCase(System.getProperty(WebsocketConstants.LEGACY_HEADERS_PROPERTY));
    }

    static void set(Exchange exchange, String name, String legacyName, Object value) {
        exchange.getIn().setHeader(name, value);
        if (isLegacyEnabled()) {
            exchange.getIn().setHeader(legacyName, value);
            // remembered to tell which of the two headers the route has changed
            exchange.setProperty(name + ORIGINAL_SUFFIX, value);
        }
    }

    /**
     * The value of a dispatch header. The legacy header is used when it is the only one set, or when the route has
     * changed it and left the prefixed header as received from the consumer. A header set by the consumer and removed
     * by the route, under either name, is not set. Once the route has set one of the prefixed dispatch headers, the
     * legacy ones are not used, as they may come from an untrusted sender.
     */
    static Object get(Exchange exchange, String name, String legacyName) {
        Object value = exchange.getIn().getHeader(name);
        if (!isLegacyEnabled() || isSetByRoute(exchange, name)) {
            return value;
        }
        // the prefixed header is now either missing or as received from the consumer
        Object legacy = exchange.getIn().getHeader(legacyName);
        if (legacy == null) {
            return null;
        }
        if (legacy.equals(exchange.getProperty(name + ORIGINAL_SUFFIX))
                || isSetByRoute(exchange, WebsocketConstants.CONNECTION_KEY)
                || isSetByRoute(exchange, WebsocketConstants.CONNECTION_KEY_LIST)) {
            return value;
        }
        if (LEGACY_WARNED.compareAndSet(false, true)) {
            LOG.warn("Using the deprecated '{}' header, use '{}' instead. Set the system property {}=false to disable"
                     + " the deprecated headers.",
                    legacyName, name, WebsocketConstants.LEGACY_HEADERS_PROPERTY);
        }
        return legacy;
    }

    /** Whether the prefixed header has another value than the one set by the consumer, if any. */
    private static boolean isSetByRoute(Exchange exchange, String name) {
        Object value = exchange.getIn().getHeader(name);
        return value != null && !value.equals(exchange.getProperty(name + ORIGINAL_SUFFIX));
    }

    /** Whether a client must not be able to set this header through a query parameter. */
    static boolean isReserved(String name) {
        String lower = name.toLowerCase(Locale.ENGLISH);
        return lower.startsWith("camel") || lower.startsWith("org.apache.camel") || lower.startsWith("websocket.");
    }
}
