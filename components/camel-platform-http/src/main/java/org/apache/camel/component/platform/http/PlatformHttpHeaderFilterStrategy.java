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
package org.apache.camel.component.platform.http;

import org.apache.camel.support.DefaultHeaderFilterStrategy;
import org.apache.camel.support.http.HttpUtil;

/**
 * A copy of {@code org.apache.camel.http.common.HttpHeaderFilterStrategy}. Keep in sync or refactor
 * {@code camel-http-common} not to depend on {@code jakarta.servlet-api} and then use the
 * {@code HttpHeaderFilterStrategy} from there.
 *
 * @deprecated use {@link org.apache.camel.http.common.HttpHeaderFilterStrategy} instead.
 */
@Deprecated
public class PlatformHttpHeaderFilterStrategy extends DefaultHeaderFilterStrategy {

    public PlatformHttpHeaderFilterStrategy() {
        initialize();
    }

    protected void initialize() {
        HttpUtil.addCommonFilters(getOutFilter());

        setLowerCase(true);

        // CVE-2026-46592: an HTTP client must not select the operation invoked by a cxf/cxfrs producer through the
        // legacy (non Camel prefixed) camel-cxf operation headers
        getInFilter().add("operationname");
        getInFilter().add("operationnamespace");
        // unlike the other HTTP strategies, Camel headers are not filtered on inbound here, so the prefixed
        // camel-cxf operation headers must be filtered explicitly as well
        getInFilter().add("camelcxfoperationname");
        getInFilter().add("camelcxfoperationnamespace");

        // CVE-2026-71300: a client must not choose the WebSocket peers through the legacy camel-atmosphere-websocket headers
        getInFilter().add("websocket.connectionkey");
        getInFilter().add("websocket.connectionkey.list");
        getInFilter().add("websocket.sendtoall");
        getInFilter().add("websocket.eventtype");
        getInFilter().add("websocket.errortype");

        // Camel headers are not filtered on inbound here, so the prefixed ones are filtered explicitly
        getInFilter().add("camelatmospherewebsocketconnectionkey");
        getInFilter().add("camelatmospherewebsocketconnectionkeylist");
        getInFilter().add("camelatmospherewebsocketsendtoall");
        getInFilter().add("camelatmospherewebsocketeventtype");
        getInFilter().add("camelatmospherewebsocketerrortype");

        // filter headers begin with "Camel" or "org.apache.camel"
        // must ignore case for Http based transports
        setOutFilterStartsWith(CAMEL_FILTER_STARTS_WITH);
    }
}
