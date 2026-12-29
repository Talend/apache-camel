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

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.impl.DefaultCamelContext;
import org.apache.camel.support.DefaultExchange;
import org.apache.camel.test.infra.common.http.WebsocketTestClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebsocketHeadersCompatibilityTest extends WebsocketCamelRouterTestSupport {

    private static final String NAME = WebsocketConstants.CONNECTION_KEY;
    private static final String LEGACY = WebsocketConstants.LEGACY_CONNECTION_KEY;
    private static final String LIST = WebsocketConstants.CONNECTION_KEY_LIST;
    private static final String LEGACY_LIST = WebsocketConstants.LEGACY_CONNECTION_KEY_LIST;

    private final AtomicReference<String> listener = new AtomicReference<>();

    @AfterEach
    void clearProperty() {
        System.clearProperty(WebsocketConstants.LEGACY_HEADERS_PROPERTY);
    }

    @Test
    void routeRedirectsWithTheLegacyHeader() throws Exception {
        assertRedirected("legacy");
    }

    @Test
    void routeRedirectsWithThePrefixedHeader() throws Exception {
        assertRedirected("prefixed");
    }

    private void assertRedirected(String path) throws Exception {
        WebsocketTestClient target = new WebsocketTestClient("ws://localhost:" + PORT + "/" + path);
        target.connect();
        target.sendTextMessage("register");
        for (int i = 0; i < 100 && listener.get() == null; i++) {
            Thread.sleep(100);
        }
        WebsocketTestClient sender = new WebsocketTestClient("ws://localhost:" + PORT + "/" + path);
        sender.connect();
        sender.sendTextMessage("hello");

        assertTrue(target.await(10));
        assertEquals("hello", target.getReceived(String.class).get(0));
        assertTrue(sender.getReceived(String.class).isEmpty());
        sender.close();
        target.close();
    }

    @Test
    void legacyHeadersCanBeDisabled() {
        System.setProperty(WebsocketConstants.LEGACY_HEADERS_PROPERTY, "false");
        Exchange exchange = new DefaultExchange(new DefaultCamelContext());
        WebsocketHeaders.set(exchange, NAME, LEGACY, "sender");
        assertNull(exchange.getIn().getHeader(LEGACY));
        exchange.getIn().setHeader(LEGACY, "other");
        assertEquals("sender", WebsocketHeaders.get(exchange, NAME, LEGACY));
    }

    @Test
    void legacyHeadersCannotOverrideThePrefixedHeaderOfTheRoute() {
        Exchange exchange = newExchange();
        exchange.getIn().setHeader(NAME, "trusted");
        exchange.getIn().setHeader(LEGACY, "injected");
        exchange.getIn().setHeader(LEGACY_LIST, List.of("injected"));
        assertDispatch(exchange, null, "trusted");

        exchange = newExchange();
        exchange.getIn().setHeader(LIST, List.of("trusted"));
        exchange.getIn().setHeader(LEGACY, "injected");
        exchange.getIn().setHeader(LEGACY_LIST, List.of("injected"));
        assertDispatch(exchange, List.of("trusted"), null);
    }

    @Test
    void legacyHeadersAreUsedWithoutPrefixedHeader() {
        Exchange exchange = newExchange();
        exchange.getIn().setHeader(LEGACY, "a");
        exchange.getIn().setHeader(LEGACY_LIST, List.of("b"));
        assertDispatch(exchange, List.of("b"), "a");
    }

    @Test
    void routeRemovesTheKeyListOfTheConsumer() {
        // each name of the list, with each name of the fallback key
        for (String removed : List.of(LIST, LEGACY_LIST)) {
            for (String key : List.of(NAME, LEGACY)) {
                Exchange exchange = newExchange();
                WebsocketHeaders.set(exchange, LIST, LEGACY_LIST, List.of("failed"));
                assertDispatch(exchange, List.of("failed"), null);
                exchange.getIn().removeHeader(removed);
                exchange.getIn().setHeader(key, "fallback");
                assertDispatch(exchange, null, "fallback");
            }
        }
    }

    private static Exchange newExchange() {
        return new DefaultExchange(new DefaultCamelContext());
    }

    private static void assertDispatch(Exchange exchange, List<String> keys, String key) {
        assertEquals(keys, WebsocketHeaders.get(exchange, LIST, LEGACY_LIST));
        assertEquals(key, WebsocketHeaders.get(exchange, NAME, LEGACY));
    }

    @Test
    void queryParametersCannotSetDispatchHeaders() {
        assertTrue(WebsocketHeaders.isReserved("websocket.connectionKey.list"));
        assertTrue(WebsocketHeaders.isReserved("camelAtmosphereWebsocketConnectionKeyList"));
    }

    @Override
    protected RouteBuilder createRouteBuilder() {
        return new RouteBuilder() {
            public void configure() {
                redirect("legacy", LEGACY);
                redirect("prefixed", NAME);
            }

            private void redirect(String path, String header) {
                String uri = "atmosphere-websocket:///" + path;
                from(uri).process(exchange -> {
                    if ("register".equals(exchange.getIn().getBody(String.class))) {
                        listener.set(exchange.getIn().getHeader(NAME, String.class));
                        exchange.setRouteStop(true);
                    } else {
                        exchange.getIn().setHeader(header, listener.get());
                    }
                }).to(uri);
            }
        };
    }
}
