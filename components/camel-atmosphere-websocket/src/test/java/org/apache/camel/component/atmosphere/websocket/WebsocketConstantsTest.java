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

import org.apache.camel.impl.DefaultCamelContext;
import org.apache.camel.support.DefaultExchange;
import org.apache.camel.support.DefaultHeaderFilterStrategy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CVE-2026-71300: the dispatch headers must be in the Camel namespace, so that transports filter them.
 */
class WebsocketConstantsTest {

    @Test
    void dispatchHeadersAreFilteredFromInboundMessages() throws Exception {
        DefaultHeaderFilterStrategy strategy = new DefaultHeaderFilterStrategy();
        strategy.setInFilterStartsWith(DefaultHeaderFilterStrategy.CAMEL_FILTER_STARTS_WITH);

        try (DefaultCamelContext context = new DefaultCamelContext()) {
            for (String header : List.of(WebsocketConstants.CONNECTION_KEY, WebsocketConstants.CONNECTION_KEY_LIST,
                    WebsocketConstants.SEND_TO_ALL, WebsocketConstants.EVENT_TYPE, WebsocketConstants.ERROR_TYPE)) {
                assertTrue(strategy.applyFilterToExternalHeaders(header, "value", new DefaultExchange(context)), header);
            }
        }
    }
}
