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
package org.apache.camel.component.cxf.jaxrs;

import org.apache.camel.component.cxf.common.message.CxfConstants;
import org.apache.camel.support.DefaultHeaderFilterStrategy;

public class CxfRsHeaderFilterStrategy extends DefaultHeaderFilterStrategy {

    public CxfRsHeaderFilterStrategy() {
        initialize();
    }

    protected void initialize() {

        getOutFilter().add(CxfConstants.OPERATION_NAME.toLowerCase());
        // legacy (non Camel prefixed) operation headers must neither leak out nor be set by a client (CVE-2026-46592)
        getOutFilter().add(CxfConstants.LEGACY_OPERATION_NAME.toLowerCase());
        getOutFilter().add(CxfConstants.LEGACY_OPERATION_NAMESPACE.toLowerCase());
        getInFilter().add(CxfConstants.LEGACY_OPERATION_NAME.toLowerCase());
        getInFilter().add(CxfConstants.LEGACY_OPERATION_NAMESPACE.toLowerCase());

        // CVE-2026-71300: a client must not choose the WebSocket peers through the legacy camel-atmosphere-websocket headers
        getOutFilter().add("websocket.connectionkey");
        getOutFilter().add("websocket.connectionkey.list");
        getOutFilter().add("websocket.sendtoall");
        getOutFilter().add("websocket.eventtype");
        getOutFilter().add("websocket.errortype");
        getInFilter().add("websocket.connectionkey");
        getInFilter().add("websocket.connectionkey.list");
        getInFilter().add("websocket.sendtoall");
        getInFilter().add("websocket.eventtype");
        getInFilter().add("websocket.errortype");

        getOutFilter().add("Content-Type".toLowerCase());
        // Support to filter the Content-Type case insensitive
        setLowerCase(true);

        // filter headers begin with "Camel" or "org.apache.camel"
        setOutFilterStartsWith(CAMEL_FILTER_STARTS_WITH);
        setInFilterStartsWith(CAMEL_FILTER_STARTS_WITH);

    }

}
